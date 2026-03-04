package backend.academy.linktracker.scrapper.mapper;

import backend.academy.linktracker.scrapper.dto.AddLinkRequest;
import backend.academy.linktracker.scrapper.dto.Link;
import backend.academy.linktracker.scrapper.dto.LinkResponse;
import org.springframework.stereotype.Component;

@Component
public class LinkMapper {

    Link fromAddLinkRequest(AddLinkRequest request) {
        return new Link(request.link(), request.tags(), request.filters());
    }

    LinkResponse toLinkResponse(long id, Link link) {
        return new LinkResponse(id, link.url(), link.tags(), link.filters());
    }
}
