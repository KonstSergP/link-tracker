package backend.academy.linktracker.scrapper.service;

import static java.time.LocalDateTime.now;

import backend.academy.linktracker.scrapper.exception.ChatNotExistException;
import backend.academy.linktracker.scrapper.exception.LinkAlreadyExistsException;
import backend.academy.linktracker.scrapper.exception.LinkNotExistException;
import backend.academy.linktracker.scrapper.model.Link;
import backend.academy.linktracker.scrapper.repository.ChatRepository;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LinkService {

    private final LinkRepository linkRepository;
    private final ChatRepository chatRepository;

    @Cacheable(value = "links", key = "#chatId")
    public List<Link> getLinks(long chatId, int limit, int offset) {
        checkChatExists(chatId);
        return linkRepository.getLinksByChatId(chatId, limit, offset);
    }

    @CacheEvict(value = "links", key = "#chatId")
    public Link addLink(long chatId, Link linkToAdd) {
        checkChatExists(chatId);
        if (linkRepository.existsByChatIdAndUrl(chatId, linkToAdd.url())) {
            throw new LinkAlreadyExistsException();
        }

        linkRepository.addLinkToChat(chatId, linkToAdd, now(), now());

        return linkToAdd;
    }

    @CacheEvict(value = "links", key = "#chatId")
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
