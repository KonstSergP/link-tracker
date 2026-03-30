package backend.academy.linktracker.scrapper.controller.http;

import backend.academy.linktracker.scrapper.dto.link.AddLinkRequest;
import backend.academy.linktracker.scrapper.dto.link.LinkResponse;
import backend.academy.linktracker.scrapper.dto.link.ListLinksResponse;
import backend.academy.linktracker.scrapper.dto.link.RemoveLinkRequest;
import backend.academy.linktracker.scrapper.mapper.LinkMapper;
import backend.academy.linktracker.scrapper.model.Link;
import backend.academy.linktracker.scrapper.service.LinkService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/links")
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.bot", name = "client-type", havingValue = "http", matchIfMissing = true)
public class HttpLinksController {

    private final LinkService linkService;
    private final LinkMapper linkMapper;

    @GetMapping
    public ListLinksResponse getLinks(
            @RequestHeader("Tg-Chat-Id") long tgChatId,
            @RequestParam(defaultValue = "100") int limit,
            @RequestParam(defaultValue = "0") int offset) {

        List<Link> links = linkService.getLinks(tgChatId, limit, offset);

        List<LinkResponse> responses =
                links.stream().map(l -> linkMapper.toLinkResponse(tgChatId, l)).toList();
        return new ListLinksResponse(responses, responses.size());
    }

    @PostMapping
    public LinkResponse addLink(
            @RequestHeader("Tg-Chat-Id") long tgChatId, @RequestBody @Valid AddLinkRequest request) {

        Link linkToAdd = linkMapper.fromAddLinkRequest(request);
        Link savedLink = linkService.addLink(tgChatId, linkToAdd);
        return linkMapper.toLinkResponse(tgChatId, savedLink);
    }

    @DeleteMapping
    public LinkResponse deleteLink(
            @RequestHeader("Tg-Chat-Id") long tgChatId, @RequestBody @Valid RemoveLinkRequest request) {

        Link deletedLink = linkService.removeLink(tgChatId, request.link());
        return linkMapper.toLinkResponse(tgChatId, deletedLink);
    }
}
