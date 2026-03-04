package backend.academy.linktracker.scrapper.repository;

import backend.academy.linktracker.scrapper.dto.Link;
import java.util.List;
import java.util.Optional;

public interface LinksRepository {

    void addLink(Long id, Link link);

    boolean existsByIdAndUrl(Long id, String url);

    Optional<Link> removeByIdAndUrl(Long id, String url);

    void removeById(Long id);

    List<Link> getLinksByChatId(Long id);
}
