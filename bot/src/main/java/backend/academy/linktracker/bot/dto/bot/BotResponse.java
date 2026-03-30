package backend.academy.linktracker.bot.dto.bot;

import com.pengrad.telegrambot.model.request.Keyboard;

public record BotResponse(String text, Keyboard keyboard) {
    public BotResponse(String text) {
        this(text, null);
    }
}
