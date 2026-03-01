package backend.academy.linktracker.bot.command;

import backend.academy.linktracker.bot.dto.BotResponse;
import backend.academy.linktracker.bot.repository.UserRepository;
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

    private final UserRepository userRepository;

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

        if (!userRepository.isUserRegistered(chatId)) {
            userRepository.registerUser(chatId);
            return new BotResponse(firstMessage);
        } else {
            return new BotResponse(nextMessage);
        }
    }
}
