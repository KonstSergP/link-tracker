package backend.academy.linktracker.scrapper.repository.jdbc;

import backend.academy.linktracker.scrapper.model.Link;
import backend.academy.linktracker.scrapper.model.TrackedLink;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.AbstractMap.SimpleEntry;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.database", name = "access-type", havingValue = "jdbc", matchIfMissing = true)
public class JdbcLinkRepository implements LinkRepository {

    private final JdbcClient jdbcClient;

    @Override
    @Transactional
    public void addLinkToChat(Long chatId, Link link, LocalDateTime check, LocalDateTime update) {
        Long linkId = jdbcClient
                .sql(
                        "INSERT INTO links (url, last_checked_at, last_updated_at) VALUES (?, ?, ?) ON CONFLICT (url) DO UPDATE SET url = EXCLUDED.url"
                                + " RETURNING id")
                .param(link.url())
                .param(check)
                .param(update)
                .query(Long.class)
                .single();

        Long subscriptionId = jdbcClient
                .sql("INSERT INTO link_chat (chat_id, link_id) VALUES (?, ?) ON CONFLICT (chat_id, link_id) DO"
                        + " UPDATE SET chat_id = EXCLUDED.chat_id RETURNING id")
                .param(chatId)
                .param(linkId)
                .query(Long.class)
                .single();

        if (link.tags() != null) {
            for (var tag : link.tags()) {
                Long tagId = jdbcClient
                        .sql("INSERT INTO tags (name) VALUES (?) ON CONFLICT (name) DO UPDATE SET name ="
                                + " EXCLUDED.name RETURNING id")
                        .param(tag)
                        .query(Long.class)
                        .single();

                jdbcClient
                        .sql("INSERT INTO link_tag (link_chat_id, tag_id) VALUES (?, ?) ON CONFLICT DO NOTHING")
                        .param(subscriptionId)
                        .param(tagId)
                        .update();
            }
        }
    }

    @Override
    public boolean existsByChatIdAndUrl(Long chatId, String url) {
        Integer count = jdbcClient
                .sql("""
                        SELECT count(*) FROM link_chat lc
                        JOIN links l ON lc.link_id = l.id
                        WHERE lc.chat_id = ? AND l.url = ?
                    """)
                .param(chatId)
                .param(url)
                .query(Integer.class)
                .single();
        return count > 0;
    }

    @Override
    @Transactional
    public Optional<Link> removeByChatIdAndUrl(Long chatId, String url) {
        Optional<Map.Entry<Long, Link>> linkDataOpt = jdbcClient
                .sql("""
                        SELECT l.id as link_id, l.url, array_agg(t.name) as tags
                        FROM links l
                        JOIN link_chat lc ON l.id = lc.link_id
                        LEFT JOIN link_tag lt ON lc.id = lt.link_chat_id
                        LEFT JOIN tags t ON lt.tag_id = t.id
                        WHERE lc.chat_id = ? AND l.url = ?
                        GROUP BY l.id, l.url
                    """)
                .param(chatId)
                .param(url)
                .query((rs, _) -> {
                    Long linkId = rs.getLong("link_id");
                    Link link = mapRowToLink(rs);
                    return (Map.Entry<Long, Link>) new SimpleEntry<>(linkId, link);
                })
                .optional();

        if (linkDataOpt.isEmpty()) {
            return Optional.empty();
        }

        Long linkId = linkDataOpt.orElseThrow().getKey();
        Link linkToDelete = linkDataOpt.orElseThrow().getValue();

        jdbcClient
                .sql("DELETE FROM link_chat WHERE chat_id = ? AND link_id = ?")
                .param(chatId)
                .param(linkId)
                .update();

        Integer remain = jdbcClient
                .sql("SELECT count(*) FROM link_chat WHERE link_id = ?")
                .param(linkId)
                .query(Integer.class)
                .single();

        if (remain == 0) {
            jdbcClient.sql("DELETE FROM links WHERE id = ?").param(linkId).update();
        }

        return Optional.of(linkToDelete);
    }

    @Override
    public List<Link> getLinksByChatId(Long chatId, int limit, int offset) {
        return jdbcClient
                .sql("""
                        SELECT l.url, array_agg(t.name) as tags
                        FROM links l
                        JOIN link_chat lc ON l.id = lc.link_id
                        LEFT JOIN link_tag lt ON lc.id = lt.link_chat_id
                        LEFT JOIN tags t ON lt.tag_id = t.id
                        WHERE lc.chat_id = ?
                        GROUP BY l.id, l.url
                        LIMIT ? OFFSET ?
                    """)
                .param(chatId)
                .param(limit)
                .param(offset)
                .query((rs, _) -> mapRowToLink(rs))
                .list();
    }

    @Override
    public List<TrackedLink> findAllOutdatedLinks(long intervalMillis, int limit) {
        return jdbcClient
                .sql("SELECT id, url, last_updated_at as last_update, last_checked_at as last_check FROM links"
                        + " WHERE last_checked_at IS NULL OR EXTRACT(EPOCH FROM (now() - last_checked_at)) * 1000"
                        + " > ? LIMIT ?")
                .param(intervalMillis)
                .param(limit)
                .query(TrackedLink.class)
                .list();
    }

    @Override
    public List<Long> findChatIdsByLinkId(Long linkId) {
        return jdbcClient
                .sql("SELECT chat_id FROM link_chat WHERE link_id = ?")
                .param(linkId)
                .query(Long.class)
                .list();
    }

    @Override
    public void updateTimestamps(Long linkId, LocalDateTime lastCheck, LocalDateTime lastUpdate) {
        jdbcClient
                .sql("UPDATE links SET last_checked_at = ?, last_updated_at = ? WHERE id = ?")
                .param(lastCheck)
                .param(lastUpdate)
                .param(linkId)
                .update();
    }

    private Link mapRowToLink(ResultSet rs) throws SQLException {
        String url = rs.getString("url");

        java.sql.Array tagsArray = rs.getArray("tags");
        List<String> tags = List.of();

        if (tagsArray != null) {
            String[] tagsStr = (String[]) tagsArray.getArray();
            if (tagsStr.length > 0 && tagsStr[0] != null) {
                tags = Arrays.asList(tagsStr);
            }
        }
        return new Link(url, tags, List.of());
    }
}
