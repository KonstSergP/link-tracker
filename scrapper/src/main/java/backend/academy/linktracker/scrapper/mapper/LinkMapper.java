package backend.academy.linktracker.scrapper.mapper;

import backend.academy.linktracker.scrapper.dto.link.AddLinkRequest;
import backend.academy.linktracker.scrapper.dto.link.LinkResponse;
import backend.academy.linktracker.scrapper.model.Link;
import org.springframework.stereotype.Component;

@Component
public class LinkMapper {

    public Link fromAddLinkRequest(AddLinkRequest request) {
        return new Link(request.link(), request.tags(), request.filters());
    }

    public LinkResponse toLinkResponse(long id, Link link) {
        return new LinkResponse(id, link.url(), link.tags(), link.filters());
    }
}
