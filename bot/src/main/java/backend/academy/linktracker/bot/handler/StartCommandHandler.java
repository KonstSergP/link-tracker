package backend.academy.linktracker.bot.handler;

import backend.academy.linktracker.bot.client.ScrapperClient;
import backend.academy.linktracker.bot.dto.bot.BotResponse;
import backend.academy.linktracker.bot.exception.ChatAlreadyExistsException;
import com.pengrad.telegrambot.model.Update;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class StartCommandHandler implements CommandHandler {

    private static final String firstMessage =
            "Добро пожаловать! Используйте /help, чтобы посмотреть доступные команды.";
    private static final String nextMessage =
            "С возвращением! Вы уже зарегистрированы. Используйте /help для просмотра команд.";

    private final ScrapperClient client;

    @Override
    public String command() {
        return "start";
    }

    @Override
    public String description() {
        return "Запустить бота";
    }

    @Override
    public BotResponse handle(Update update) {
        long chatId = update.message().chat().id();
        try {
            client.registerChat(chatId);
            return new BotResponse(firstMessage);
        } catch (ChatAlreadyExistsException e) {
            return new BotResponse(nextMessage);
        } catch (Exception e) {
            return new BotResponse("Сервис временно недоступен.");
        }
    }
}
