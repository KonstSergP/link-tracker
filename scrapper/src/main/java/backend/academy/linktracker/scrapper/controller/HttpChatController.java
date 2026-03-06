package backend.academy.linktracker.scrapper.controller;

import backend.academy.linktracker.scrapper.exception.ChatAlreadyExistsException;
import backend.academy.linktracker.scrapper.exception.ChatNotExistException;
import backend.academy.linktracker.scrapper.repository.ChatRepository;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/tg-chat")
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.bot", name = "client-type", havingValue = "http", matchIfMissing = true)
public class HttpChatController {

    private final ChatRepository chatRepository;
    private final LinkRepository linksRepository;

    @PostMapping("/{id}")
    public void addChat(@PathVariable("id") long id) {
        if (chatRepository.isChatRegistered(id)) throw new ChatAlreadyExistsException();
        chatRepository.registerChat(id);
    }

    @DeleteMapping("/{id}")
    public void deleteChat(@PathVariable("id") long id) {
        if (!chatRepository.isChatRegistered(id)) throw new ChatNotExistException();
        linksRepository.removeById(id);
        chatRepository.removeChat(id);
    }
}
