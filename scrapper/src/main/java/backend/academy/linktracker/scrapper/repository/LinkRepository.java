package backend.academy.linktracker.scrapper.repository;

import backend.academy.linktracker.scrapper.model.Link;
import backend.academy.linktracker.scrapper.model.TrackedLink;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface LinkRepository {

    void addLinkToChat(Long chatId, Link link, LocalDateTime check, LocalDateTime update);

    boolean existsByChatIdAndUrl(Long chatId, String url);

    Optional<Link> removeByChatIdAndUrl(Long chatId, String url);

    List<Link> getLinksByChatId(Long chatId, int limit, int offset);

    List<TrackedLink> findAllOutdatedLinks(long intervalMillis, int limit);

    List<Long> findChatIdsByLinkId(Long linkId);

    void updateTimestamps(Long linkId, LocalDateTime lastCheck, LocalDateTime lastUpdate);
}
