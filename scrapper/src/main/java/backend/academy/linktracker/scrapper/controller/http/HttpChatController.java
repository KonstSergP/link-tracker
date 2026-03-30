package backend.academy.linktracker.scrapper.controller.http;

import backend.academy.linktracker.scrapper.service.TgChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/tg-chat")
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.bot", name = "client-type", havingValue = "http", matchIfMissing = true)
public class HttpChatController {

    private final TgChatService chatService;

    @PostMapping("/{id}")
    public void addChat(@PathVariable("id") long id) {
        chatService.register(id);
    }

    @DeleteMapping("/{id}")
    public void deleteChat(@PathVariable("id") long id) {
        chatService.unregister(id);
    }
}
