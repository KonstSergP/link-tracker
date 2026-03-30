package backend.academy.linktracker.bot.controller.http;

import backend.academy.linktracker.bot.dto.link.LinkUpdateRequest;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.request.SendMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.scrapper", name = "client-type", havingValue = "http", matchIfMissing = true)
public class HttpUpdatesController {

    private final TelegramBot bot;

    @PostMapping("/updates")
    void updates(@RequestBody LinkUpdateRequest body) {
        for (long id : body.tgChatIds()) {
            var sendMessage = new SendMessage(id, body.description());
            bot.execute(sendMessage);
        }
    }
}
