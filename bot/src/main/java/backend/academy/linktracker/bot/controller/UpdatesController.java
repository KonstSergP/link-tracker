package backend.academy.linktracker.bot.controller;

import backend.academy.linktracker.bot.dto.LinkUpdate;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.request.SendMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequiredArgsConstructor
public class UpdatesController {

    private final TelegramBot bot;

    @PostMapping("/updates")
    void updates(@RequestBody LinkUpdate body) {
        for (long id : body.tgChatIds()) {
            var sendMessage = new SendMessage(id, body.description());
            bot.execute(sendMessage);
        }
    }
}
