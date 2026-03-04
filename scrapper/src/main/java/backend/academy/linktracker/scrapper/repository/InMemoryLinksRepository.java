package backend.academy.linktracker.scrapper.repository;

import backend.academy.linktracker.scrapper.dto.Link;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class InMemoryLinksRepository implements LinksRepository {

    private final Map<Long, List<Link>> links = new HashMap<>();

    @Override
    public void addLink(Long id, Link link) {
        links.computeIfAbsent(id, _ -> new ArrayList<>()).add(link);
    }

    @Override
    public boolean existsByIdAndUrl(Long id, String url) {
        return links.getOrDefault(id, List.of()).stream()
                .anyMatch(link -> link.url().equals(url));
    }

    @Override
    public Optional<Link> removeByIdAndUrl(Long id, String url) {
        List<Link> chatLinks = links.get(id);
        if (chatLinks == null) {
            return Optional.empty();
        }

        Optional<Link> found =
                chatLinks.stream().filter(l -> l.url().equals(url)).findFirst();
        found.ifPresent(chatLinks::remove);
        return found;
    }

    @Override
    public void removeById(Long id) {
        links.remove(id);
    }

    @Override
    public List<Link> getLinksByChatId(Long id) {
        return List.copyOf(links.getOrDefault(id, List.of()));
    }
}
