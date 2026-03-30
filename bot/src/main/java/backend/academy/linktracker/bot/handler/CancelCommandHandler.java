package backend.academy.linktracker.bot.handler;

import backend.academy.linktracker.bot.dto.bot.BotResponse;
import backend.academy.linktracker.bot.repository.SessionRepository;
import com.pengrad.telegrambot.model.Update;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CancelCommandHandler implements CommandHandler {

    private final SessionRepository sessions;

    @Override
    public String command() {
        return "cancel";
    }

    @Override
    public String description() {
        return "Отменить текущий процесс";
    }

    @Override
    public BotResponse handle(Update update) {
        long chatId = update.message().chat().id();
        sessions.clearSession(chatId);
        return new BotResponse("Процесс отменён");
    }
}
