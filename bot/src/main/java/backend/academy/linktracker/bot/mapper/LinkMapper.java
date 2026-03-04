package backend.academy.linktracker.bot.mapper;


import backend.academy.linktracker.bot.dto.AddLinkRequest;
import backend.academy.linktracker.bot.model.Link;
import backend.academy.linktracker.bot.dto.LinkResponse;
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
