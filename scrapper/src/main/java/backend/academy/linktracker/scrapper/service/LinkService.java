package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.exception.ChatNotExistException;
import backend.academy.linktracker.scrapper.exception.LinkAlreadyExistsException;
import backend.academy.linktracker.scrapper.exception.LinkNotExistException;
import backend.academy.linktracker.scrapper.model.Link;
import backend.academy.linktracker.scrapper.repository.ChatRepository;
import backend.academy.linktracker.scrapper.repository.LinkRepository;

import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import static java.time.LocalDateTime.now;

@Service
@RequiredArgsConstructor
public class LinkService {

    private final LinkRepository linkRepository;
    private final ChatRepository chatRepository;

    public List<Link> getLinks(long chatId, int limit, int offset) {
        checkChatExists(chatId);
        return linkRepository.getLinksByChatId(chatId, limit, offset);
    }

    public Link addLink(long chatId, Link linkToAdd) {
        checkChatExists(chatId);
        if (linkRepository.existsByChatIdAndUrl(chatId, linkToAdd.url())) {
            throw new LinkAlreadyExistsException();
        }

        linkRepository.addLinkToChat(chatId, linkToAdd, now(), now());

        return linkToAdd;
    }

    public Link removeLink(long chatId, String url) {
        checkChatExists(chatId);
        return linkRepository.removeByChatIdAndUrl(chatId, url).orElseThrow(LinkNotExistException::new);
    }

    private void checkChatExists(long chatId) {
        if (!chatRepository.isChatRegistered(chatId)) {
            throw new ChatNotExistException();
        }
    }
}
