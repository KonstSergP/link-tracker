package backend.academy.linktracker.bot.handler;

import static backend.academy.linktracker.bot.model.UserState.IDLE;
import static java.util.stream.Collectors.toMap;

import backend.academy.linktracker.bot.dto.bot.BotResponse;
import backend.academy.linktracker.bot.model.Session;
import backend.academy.linktracker.bot.repository.SessionRepository;
import com.pengrad.telegrambot.model.Update;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class StateHandler {

    private static final String HELP_MESSAGE = "Неизвестная команда. Введите /help для просмотра списка команд.";

    private final SessionRepository sessions;
    private final TrackCommandHandler trackHandler;
    private final UntrackCommandHandler untrackHandler;
    private final UnknownCommandHandler unknownCommandHandler;
    private final Map<String, CommandHandler> commands;

    public StateHandler(
            SessionRepository sessions,
            TrackCommandHandler trackHandler,
            UntrackCommandHandler untrackHandler,
            UnknownCommandHandler unknownCommandHandler,
            List<CommandHandler> commands) {
        this.sessions = sessions;
        this.trackHandler = trackHandler;
        this.untrackHandler = untrackHandler;
        this.unknownCommandHandler = unknownCommandHandler;
        this.commands = commands.stream().collect(toMap(h -> "/" + h.command(), h -> h));
    }

    public BotResponse handle(Update update) {
        String text;
        long chatId;
        if (update.callbackQuery() != null) {
            chatId = update.callbackQuery().maybeInaccessibleMessage().chat().id();
            text = update.callbackQuery().data();
        } else {
            chatId = update.message().chat().id();
            text = update.message().text().trim();
        }
        log.info("Команда: {}", text);

        Session session = sessions.getSession(chatId);

        if (text.startsWith("/")) {
            if (session != null && session.getState() != IDLE) {
                sessions.clearSession(chatId);
            }
            var handler = commands.get(extractCommand(text));
            if (handler != null) {
                return handler.handle(update);
            }
            return unknownCommandHandler.handle(update);
        }

        if (session == null || session.getState() == IDLE) {
            return new BotResponse(HELP_MESSAGE);
        }

        return switch (session.getState()) {
            case WAITING_FOR_URL, WAITING_FOR_TAGS -> trackHandler.continueDialog(update);
            case WAITING_FOR_UNTRACK_URL -> untrackHandler.continueDialog(update);
            default -> new BotResponse(HELP_MESSAGE);
        };
    }

    private String extractCommand(String text) {
        return text.split("\\s+")[0];
    }
}
