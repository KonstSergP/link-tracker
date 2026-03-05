package backend.academy.linktracker.scrapper.repository;

import backend.academy.linktracker.scrapper.mapper.LinkSubscription;
import backend.academy.linktracker.scrapper.mapper.TrackedLink;
import backend.academy.linktracker.scrapper.model.Link;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

import static java.time.OffsetDateTime.now;
import static java.time.temporal.ChronoUnit.MILLIS;
import static java.util.Optional.empty;
import static java.util.Optional.of;

@Repository
public class InMemoryLinkRepository implements LinkRepository {

    private final Map<String, TrackedLink> links = new ConcurrentHashMap<>();

    @Override
    public void addLink(Long id, Link link) {
        TrackedLink trackedLink = links.computeIfAbsent(link.url(), TrackedLink::new);
        trackedLink.getSubscriptions().put(id, new LinkSubscription(link.tags(), link.filters()));
    }

    @Override
    public boolean existsByIdAndUrl(Long id, String url) {
        TrackedLink trackedLink = links.get(url);
        return trackedLink != null && trackedLink.getSubscriptions().containsKey(id);
    }

    @Override
    public Optional<Link> removeByIdAndUrl(Long id, String url) {
        TrackedLink trackedLink = links.get(url);
        if (trackedLink == null) {
            return empty();
        }
        var sub = trackedLink.getSubscriptions().remove(id);

        if (trackedLink.getSubscriptions().isEmpty()) {
            links.remove(url);
        }

        if (sub != null) {
            return of(new Link(url, sub.tags(), sub.filters()));
        }
        return empty();
    }

    @Override
    public void removeById(Long id) {
        links.values().forEach(link -> link.getSubscriptions().remove(id));
        links.values().removeIf(link -> link.getSubscriptions().isEmpty());
    }

    @Override
    public List<Link> getLinksByChatId(Long id) {
        List<Link> userLinks = new ArrayList<>();
        for (TrackedLink link : links.values()) {
            var sub = link.getSubscriptions().get(id);
            if (sub != null) {
                userLinks.add(new Link(link.getUrl(), sub.tags(), sub.filters()));
            }
        }
        return userLinks;
    }

    @Override
    public List<TrackedLink> findAllOutdatedLinks(long intervalMillis) {
        OffsetDateTime threshold = now().minus(intervalMillis, MILLIS);
        return links.values().stream()
                    .filter(link -> link.getLastCheck().isBefore(threshold))
                    .toList();
    }

    @Override
    public void save(TrackedLink link) {
        links.put(link.getUrl(), link);
    }
}
