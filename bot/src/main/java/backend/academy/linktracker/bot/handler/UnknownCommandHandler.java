package backend.academy.linktracker.bot.handler;

import backend.academy.linktracker.bot.dto.bot.BotResponse;
import com.pengrad.telegrambot.model.Update;
import org.springframework.stereotype.Component;

@Component
public class UnknownCommandHandler {

    private static final String message =
            "Неизвестная команда. Воспользуйтесь /help, чтобы посмотреть список доступных команд.";

    public BotResponse handle(Update update) {
        return new BotResponse(message);
    }
}
