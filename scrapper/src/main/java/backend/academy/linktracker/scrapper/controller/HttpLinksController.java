package backend.academy.linktracker.scrapper.controller;

import backend.academy.linktracker.scrapper.dto.AddLinkRequest;
import backend.academy.linktracker.scrapper.dto.LinkResponse;
import backend.academy.linktracker.scrapper.dto.ListLinksResponse;
import backend.academy.linktracker.scrapper.dto.RemoveLinkRequest;
import backend.academy.linktracker.scrapper.exception.ChatNotExistException;
import backend.academy.linktracker.scrapper.exception.LinkAlreadyExistsException;
import backend.academy.linktracker.scrapper.exception.LinkNotExistException;
import backend.academy.linktracker.scrapper.mapper.LinkMapper;
import backend.academy.linktracker.scrapper.model.Link;
import backend.academy.linktracker.scrapper.repository.ChatRepository;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import backend.academy.linktracker.scrapper.service.LinkService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Optional;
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
