package backend.academy.linktracker.scrapper.repository;

import backend.academy.linktracker.scrapper.dto.Link;
import java.util.List;
import java.util.Optional;

public interface LinksRepository {

    void addLink(Long id, Link link);

    Optional<Link> removeLinkByUrl(Long id, String url);

    List<Link> getLinksByChatId(Long id);
}
