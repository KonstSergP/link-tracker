package backend.academy.linktracker.bot.mapper;

import backend.academy.linktracker.bot.dto.link.AddLinkRequest;
import backend.academy.linktracker.bot.dto.link.LinkResponse;
import backend.academy.linktracker.bot.model.Link;
import org.springframework.stereotype.Component;

@Component
public class LinkMapper {

    public AddLinkRequest toAddLinkRequest(Link link) {
        return new AddLinkRequest(link.url(), link.tags(), link.filters());
    }

    public Link fromLinkResponse(LinkResponse response) {
        return new Link(response.url(), response.tags(), response.filters());
    }
}
