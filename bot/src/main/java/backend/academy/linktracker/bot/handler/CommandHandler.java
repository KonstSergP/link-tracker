package backend.academy.linktracker.bot.handler;

import backend.academy.linktracker.bot.dto.bot.BotResponse;
import com.pengrad.telegrambot.model.Update;

public interface CommandHandler {
    String command();

    String description();

    BotResponse handle(Update update);
}
