package backend.academy.linktracker.scrapper.repository;

import backend.academy.linktracker.scrapper.IntegrationTestBase;
import backend.academy.linktracker.scrapper.model.Link;
import backend.academy.linktracker.scrapper.model.TrackedLink;
import jakarta.persistence.EntityManager;
import org.assertj.core.data.TemporalUnitWithinOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static java.time.LocalDateTime.now;
import static java.time.temporal.ChronoUnit.MILLIS;
import static org.assertj.core.api.Assertions.assertThat;

@Transactional
public abstract class LinkRepositoryTest extends IntegrationTestBase {

    @Autowired
    private JdbcClient jdbcClient;

    @Autowired
    private ChatRepository chatRepository;

    @Autowired
    private LinkRepository linkRepository;

    private static final Long CHAT_ID = 12345L;
    private static final String TEST_URL = "https://github.com/spring-projects/spring-boot";
    
    protected void flushIfNeeded() {}

    @BeforeEach
    void setUp() {
        chatRepository.registerChat(CHAT_ID);
    }

    @Test
    void shouldSaveAndRetrieveLink() {
        Link linkToSave = new Link(TEST_URL, List.of("java"), List.of());

        linkRepository.addLinkToChat(CHAT_ID, linkToSave);
        List<Link> savedLinks = linkRepository.getLinksByChatId(CHAT_ID, 10, 0);

        assertThat(savedLinks).hasSize(1);
        assertThat(savedLinks.getFirst().url()).isEqualTo(TEST_URL);
        assertThat(savedLinks.getFirst().tags()).containsExactly("java");
    }

    @Test
    void shouldDeleteLink() {
        Link linkToSave = new Link(TEST_URL, List.of(), List.of());
        linkRepository.addLinkToChat(CHAT_ID, linkToSave);

        Optional<Link> deletedLink = linkRepository.removeByChatIdAndUrl(CHAT_ID, TEST_URL);

        assertThat(deletedLink).isPresent();
        assertThat(linkRepository.getLinksByChatId(CHAT_ID, 10, 0)).isEmpty();
    }

    @Test
    void addLinkToChat_shouldAddLinkWithTags() {
        Link link = new Link("https://github.com", List.of("java", "open-source"), List.of());

        linkRepository.addLinkToChat(CHAT_ID, link);
        List<Link> links = linkRepository.getLinksByChatId(CHAT_ID, 10, 0);

        assertThat(linkRepository.existsByChatIdAndUrl(CHAT_ID, "https://github.com"))
                .isTrue();
        assertThat(links).hasSize(1);
        assertThat(links.getFirst().url()).isEqualTo("https://github.com");
        assertThat(links.getFirst().tags()).containsExactlyInAnyOrder("java", "open-source");
    }

    @Test
    void addLinkToChat_shouldAddLinkWithoutTags() {
        Link link = new Link("https://stackoverflow.com", List.of(), List.of());

        linkRepository.addLinkToChat(CHAT_ID, link);
        List<Link> links = linkRepository.getLinksByChatId(CHAT_ID, 10, 0);

        assertThat(linkRepository.existsByChatIdAndUrl(CHAT_ID, "https://stackoverflow.com"))
                .isTrue();
        assertThat(links).hasSize(1);
        assertThat(links.getFirst().tags()).isEmpty();
    }

    @Test
    void addLinkToChat_shouldHandleDuplicateLinks() {
        Long chatId = 3L;
        chatRepository.registerChat(chatId);
        Link link = new Link("https://example.com", List.of("tag1"), List.of());

        linkRepository.addLinkToChat(chatId, link);
        linkRepository.addLinkToChat(chatId, link);

        Integer count = jdbcClient
                .sql("SELECT COUNT(*) FROM link_chat WHERE chat_id = ?")
                .param(chatId)
                .query(Integer.class)
                .single();
        assertThat(count).isEqualTo(1);
    }

    @Test
    void existsByChatIdAndUrl_shouldReturnTrueForExisting() {
        linkRepository.addLinkToChat(CHAT_ID, new Link(TEST_URL, List.of(), List.of()));

        assertThat(linkRepository.existsByChatIdAndUrl(CHAT_ID, TEST_URL)).isTrue();
        assertThat(linkRepository.existsByChatIdAndUrl(CHAT_ID, "https://nonexistent.com"))
                .isFalse();
    }

    @Test
    void removeByChatIdAndUrl_shouldRemoveExistingLink() {
        Link link = new Link(TEST_URL, List.of("git"), List.of());
        linkRepository.addLinkToChat(CHAT_ID, link);

        Optional<Link> removed = linkRepository.removeByChatIdAndUrl(CHAT_ID, TEST_URL);
        assertThat(removed).isPresent();
        assertThat(removed.get().url()).isEqualTo(TEST_URL);
        assertThat(removed.get().tags()).containsExactly("git");
        assertThat(linkRepository.existsByChatIdAndUrl(CHAT_ID, TEST_URL)).isFalse();
    }

    @Test
    void removeByChatIdAndUrl_shouldReturnEmptyForNonExisting() {
        Optional<Link> removed = linkRepository.removeByChatIdAndUrl(CHAT_ID, TEST_URL);
        assertThat(removed).isEmpty();
    }

    @Test
    void getLinksByChatId_shouldReturnPaginatedLinks() {
        for (int i = 1; i <= 5; i++) {
            linkRepository.addLinkToChat(CHAT_ID, new Link("https://example.com/" + i, List.of("tag" + i), List.of()));
        }

        List<Link> firstPage = linkRepository.getLinksByChatId(CHAT_ID, 2, 0);
        assertThat(firstPage).hasSize(2);
        assertThat(firstPage.get(0).url()).isEqualTo("https://example.com/1");
        assertThat(firstPage.get(1).url()).isEqualTo("https://example.com/2");

        List<Link> secondPage = linkRepository.getLinksByChatId(CHAT_ID, 2, 2);
        assertThat(secondPage).hasSize(2);
        assertThat(secondPage.get(0).url()).isEqualTo("https://example.com/3");
        assertThat(secondPage.get(1).url()).isEqualTo("https://example.com/4");
    }

    @Test
    void findAllOutdatedLinks_shouldReturnOnlyOutdated() {
        Long linkId1 = insertLinkWithTime("https://old.com", now().minusMinutes(10), null);
        Long linkId2 = insertLinkWithTime("https://fresh.com", now().minusMinutes(1), now());
        Long linkId3 = insertLinkWithTime("https://null.com", null, null);

        long interval = 5 * 60 * 1000;
        List<TrackedLink> outdated = linkRepository.findAllOutdatedLinks(interval, 10);

        assertThat(outdated).hasSize(2);
        assertThat(outdated.stream().map(TrackedLink::getId)).containsExactlyInAnyOrder(linkId1, linkId3);
    }

    @Test
    void save_shouldUpdateLink() {
        Long linkId = insertLinkWithTime(TEST_URL, now().minusDays(1), now().minusDays(1));
        TrackedLink trackedLink = new TrackedLink(linkId, TEST_URL, now(), now());

        linkRepository.save(trackedLink);
        flushIfNeeded();

        LocalDateTime lastChecked = jdbcClient
                .sql("SELECT last_checked_at FROM links WHERE id = ?")
                .param(linkId)
                .query(LocalDateTime.class)
                .single();
        LocalDateTime lastUpdated = jdbcClient
                .sql("SELECT last_updated_at FROM links WHERE id = ?")
                .param(linkId)
                .query(LocalDateTime.class)
                .single();
        assertThat(lastChecked).isNotNull();
        assertThat(lastUpdated).isCloseTo(trackedLink.getLastUpdate(), new TemporalUnitWithinOffset(1, MILLIS));
    }

    private Long insertLinkWithTime(String url, LocalDateTime lastChecked, LocalDateTime lastUpdated) {
        String sql = "INSERT INTO links (url, last_checked_at, last_updated_at) VALUES (?, ?, ?) RETURNING id";
        return jdbcClient
                .sql(sql)
                .param(url)
                .param(lastChecked)
                .param(lastUpdated)
                .query(Long.class)
                .single();
    }
}
