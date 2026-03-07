package backend.academy.linktracker.scrapper;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.scrapper.model.Link;
import backend.academy.linktracker.scrapper.model.LinkSubscription;
import backend.academy.linktracker.scrapper.model.TrackedLink;
import backend.academy.linktracker.scrapper.repository.InMemoryLinkRepository;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class InMemoryLinkRepositoryTest {

    private InMemoryLinkRepository repository;

    @BeforeEach
    void setUp() {
        repository = new InMemoryLinkRepository();
    }

    private void setLastCheck(TrackedLink link, OffsetDateTime time) {
        ReflectionTestUtils.setField(link, "lastCheck", time);
    }

    @Test
    void addLink_newLink_createsTrackedLinkAndSubscription() {
        Long chatId = 1L;
        Link link = new Link("https://github.com/user/repo", List.of("java"), List.of("filter"));

        repository.addLink(chatId, link);

        assertThat(repository.existsByIdAndUrl(chatId, link.url())).isTrue();
        List<Link> userLinks = repository.getLinksByChatId(chatId);
        assertThat(userLinks).hasSize(1);
        Link actual = userLinks.getFirst();
        assertThat(actual.url()).isEqualTo(link.url());
        assertThat(actual.tags()).containsExactly("java");
        assertThat(actual.filters()).containsExactly("filter");
    }

    @Test
    void addLink_sameUrlDifferentChat_addsSubscription() {
        Long chat1 = 1L;
        Long chat2 = 2L;
        Link link1 = new Link("https://github.com/user/repo", List.of("java"), List.of());
        Link link2 = new Link("https://github.com/user/repo", List.of("python"), List.of("filter"));

        repository.addLink(chat1, link1);
        repository.addLink(chat2, link2);

        assertThat(repository.existsByIdAndUrl(chat1, link1.url())).isTrue();
        assertThat(repository.existsByIdAndUrl(chat2, link2.url())).isTrue();

        List<Link> linksChat1 = repository.getLinksByChatId(chat1);
        List<Link> linksChat2 = repository.getLinksByChatId(chat2);
        assertThat(linksChat1).hasSize(1);
        assertThat(linksChat2).hasSize(1);
        assertThat(linksChat1.getFirst().tags()).containsExactly("java");
        assertThat(linksChat2.getFirst().tags()).containsExactly("python");
    }

    @Test
    void existsByIdAndUrl_whenExists_returnsTrue() {
        Long chatId = 1L;
        Link link = new Link("https://github.com/user/repo", List.of(), List.of());
        repository.addLink(chatId, link);

        boolean exists = repository.existsByIdAndUrl(chatId, link.url());

        assertThat(exists).isTrue();
    }

    @Test
    void existsByIdAndUrl_whenNotExists_returnsFalse() {
        Long chatId = 1L;
        repository.addLink(chatId, new Link("url1", List.of(), List.of()));

        boolean exists = repository.existsByIdAndUrl(chatId, "url2");

        assertThat(exists).isFalse();
    }

    @Test
    void removeByIdAndUrl_removesSubscriptionAndReturnsLink() {
        Long chatId = 1L;
        Link link = new Link("https://github.com/user/repo", List.of("java"), List.of("filter"));
        repository.addLink(chatId, link);

        Optional<Link> removed = repository.removeByIdAndUrl(chatId, link.url());

        assertThat(removed).isPresent();
        assertThat(removed.get().url()).isEqualTo(link.url());
        assertThat(removed.get().tags()).containsExactly("java");
        assertThat(removed.get().filters()).containsExactly("filter");
        assertThat(repository.existsByIdAndUrl(chatId, link.url())).isFalse();
    }

    @Test
    void removeByIdAndUrl_whenLastSubscription_removesLink() {
        Long chat1 = 1L;
        Long chat2 = 2L;
        Link link1 = new Link("url", List.of(), List.of());
        Link link2 = new Link("url", List.of(), List.of());
        repository.addLink(chat1, link1);
        repository.addLink(chat2, link2);

        repository.removeByIdAndUrl(chat1, "url");

        assertThat(repository.existsByIdAndUrl(chat2, "url")).isTrue();

        repository.removeByIdAndUrl(chat2, "url");
        repository.addLink(chat1, new Link("new", List.of(), List.of()));
        assertThat(repository.existsByIdAndUrl(chat1, "url")).isFalse();
        assertThat(repository.existsByIdAndUrl(chat2, "url")).isFalse();
    }

    @Test
    void removeByIdAndUrl_whenNoSubscription_returnsEmpty() {
        Long chatId = 1L;
        repository.addLink(chatId, new Link("url1", List.of(), List.of()));

        Optional<Link> result = repository.removeByIdAndUrl(chatId, "url2");

        assertThat(result).isEmpty();
    }

    @Test
    void removeById_removesAllSubscriptionsForChat() {
        Long chat1 = 1L;
        Long chat2 = 2L;
        repository.addLink(chat1, new Link("url1", List.of("a"), List.of()));
        repository.addLink(chat1, new Link("url2", List.of("b"), List.of()));
        repository.addLink(chat2, new Link("url1", List.of("c"), List.of()));

        repository.removeById(chat1);

        assertThat(repository.getLinksByChatId(chat1)).isEmpty();
        assertThat(repository.getLinksByChatId(chat2)).hasSize(1);
        assertThat(repository.existsByIdAndUrl(chat2, "url1")).isTrue();
    }

    @Test
    void removeById_removesLinksWithNoSubscriptions() {
        Long chat1 = 1L;
        Long chat2 = 2L;
        repository.addLink(chat1, new Link("url1", List.of(), List.of()));
        repository.addLink(chat2, new Link("url1", List.of(), List.of()));
        repository.addLink(chat1, new Link("url2", List.of(), List.of()));

        repository.removeById(chat1);

        assertThat(repository.getLinksByChatId(chat2)).hasSize(1);
        assertThat(repository.getLinksByChatId(chat2).getFirst().url()).isEqualTo("url1");
        assertThat(repository.existsByIdAndUrl(chat2, "url2")).isFalse();
        assertThat(repository.getLinksByChatId(chat1)).isEmpty();
    }

    @Test
    void getLinksByChatId_returnsAllUserLinks() {
        Long chatId = 1L;
        repository.addLink(chatId, new Link("url1", List.of("tag1"), List.of("f1")));
        repository.addLink(chatId, new Link("url2", List.of("tag2"), List.of()));
        repository.addLink(2L, new Link("url3", List.of(), List.of()));

        List<Link> links = repository.getLinksByChatId(chatId);

        assertThat(links).hasSize(2);
        assertThat(links)
                .anyMatch(l -> l.url().equals("url1")
                        && l.tags().contains("tag1")
                        && l.filters().contains("f1"));
        assertThat(links)
                .anyMatch(l -> l.url().equals("url2")
                        && l.tags().contains("tag2")
                        && l.filters().isEmpty());
    }

    @Test
    void findAllOutdatedLinks_returnsOnlyOldLinks() {
        Long chatId = 1L;
        String url1 = "url1";
        String url2 = "url2";

        repository.addLink(chatId, new Link(url1, List.of(), List.of()));
        repository.addLink(chatId, new Link(url2, List.of(), List.of()));

        TrackedLink link1 = getTrackedLinkByUrl(url1);
        TrackedLink link2 = getTrackedLinkByUrl(url2);

        OffsetDateTime now = OffsetDateTime.now();
        setLastCheck(link1, now.minusSeconds(10));
        setLastCheck(link2, now);

        List<TrackedLink> outdated = repository.findAllOutdatedLinks(5000);

        assertThat(outdated).hasSize(1);
        assertThat(outdated.getFirst().getUrl()).isEqualTo(url1);
    }

    private TrackedLink getTrackedLinkByUrl(String url) {
        var linksField = ReflectionTestUtils.getField(repository, "links");
        assertThat(linksField).isNotNull();
        @SuppressWarnings("unchecked")
        var linksMap = (java.util.Map<String, TrackedLink>) linksField;
        return linksMap.get(url);
    }

    @Test
    void save_updatesOrAddsLink() {
        Long chatId = 1L;
        String url = "url";
        repository.addLink(chatId, new Link(url, List.of(), List.of()));
        TrackedLink link = getTrackedLinkByUrl(url);
        OffsetDateTime oldTime = link.getLastCheck();

        setLastCheck(link, OffsetDateTime.now().plusSeconds(10));
        repository.save(link);

        TrackedLink updated = getTrackedLinkByUrl(url);
        assertThat(updated.getLastCheck()).isAfter(oldTime);
    }

    @Test
    void save_addsNewLink() {
        TrackedLink newLink = new TrackedLink(100L, "newUrl");
        newLink.getSubscriptions().put(1L, new LinkSubscription(List.of("tag"), List.of("filter")));

        repository.save(newLink);

        assertThat(repository.existsByIdAndUrl(1L, "newUrl")).isTrue();
        List<Link> links = repository.getLinksByChatId(1L);
        assertThat(links).hasSize(1);
        assertThat(links.getFirst().tags()).containsExactly("tag");
    }
}
