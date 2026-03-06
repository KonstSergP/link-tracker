package backend.academy.linktracker.scrapper.controller;

import backend.academy.linktracker.scrapper.dto.AddLinkRequest;
import backend.academy.linktracker.scrapper.model.Link;
import backend.academy.linktracker.scrapper.dto.LinkResponse;
import backend.academy.linktracker.scrapper.dto.ListLinksResponse;
import backend.academy.linktracker.scrapper.dto.RemoveLinkRequest;
import backend.academy.linktracker.scrapper.exception.ChatNotExistException;
import backend.academy.linktracker.scrapper.exception.LinkAlreadyExistsException;
import backend.academy.linktracker.scrapper.exception.LinkNotExistException;
import backend.academy.linktracker.scrapper.mapper.LinkMapper;
import backend.academy.linktracker.scrapper.repository.ChatRepository;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/links")
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.bot", name = "client-type", havingValue = "http", matchIfMissing = true)
public class HttpLinksController {

    private final LinkRepository linksRepository;
    private final ChatRepository chatRepository;
    private final LinkMapper linkMapper;

    @GetMapping
    public ListLinksResponse getLinks(@RequestHeader("Tg-Chat-Id") long tgChatId) {
        if (!chatRepository.isChatRegistered(tgChatId)) throw new ChatNotExistException();

        List<Link> links = linksRepository.getLinksByChatId(tgChatId);
        List<LinkResponse> responses =
                links.stream().map(l -> linkMapper.toLinkResponse(tgChatId, l)).toList();
        return new ListLinksResponse(responses, responses.size());
    }

    @PostMapping
    public LinkResponse addLink(
            @RequestHeader("Tg-Chat-Id") long tgChatId, @RequestBody @Valid AddLinkRequest request) {
        if (!chatRepository.isChatRegistered(tgChatId)) throw new ChatNotExistException();
        if (linksRepository.existsByIdAndUrl(tgChatId, request.link())) throw new LinkAlreadyExistsException();

        Link link = linkMapper.fromAddLinkRequest(request);
        linksRepository.addLink(tgChatId, link);

        return linkMapper.toLinkResponse(tgChatId, link);
    }

    @DeleteMapping
    public LinkResponse deleteLink(
            @RequestHeader("Tg-Chat-Id") long tgChatId, @RequestBody @Valid RemoveLinkRequest request) {
        if (!chatRepository.isChatRegistered(tgChatId)) throw new ChatNotExistException();

        Optional<Link> link = linksRepository.removeByIdAndUrl(tgChatId, request.link());

        return linkMapper.toLinkResponse(tgChatId, link.orElseThrow(LinkNotExistException::new));
    }
}
