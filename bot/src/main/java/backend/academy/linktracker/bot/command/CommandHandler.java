package backend.academy.linktracker.bot.command;

import backend.academy.linktracker.bot.dto.BotResponse;
import com.pengrad.telegrambot.model.Update;

public interface CommandHandler {
    String command();

    String description();

    BotResponse handle(Update update);
}
