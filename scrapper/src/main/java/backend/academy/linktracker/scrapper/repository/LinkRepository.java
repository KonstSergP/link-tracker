package backend.academy.linktracker.scrapper.repository;

import backend.academy.linktracker.scrapper.mapper.TrackedLink;
import backend.academy.linktracker.scrapper.model.Link;
import java.util.List;
import java.util.Optional;

public interface LinkRepository {

    void addLink(Long id, Link link);

    boolean existsByIdAndUrl(Long id, String url);

    Optional<Link> removeByIdAndUrl(Long id, String url);

    void removeById(Long id);

    List<Link> getLinksByChatId(Long id);

    List<TrackedLink> findAllOutdatedLinks(long intervalMillis);

    void save(TrackedLink link);
}
