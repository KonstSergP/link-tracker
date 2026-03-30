package backend.academy.linktracker.bot.handler;

import static backend.academy.linktracker.bot.model.UserState.WAITING_FOR_TAGS;
import static backend.academy.linktracker.bot.model.UserState.WAITING_FOR_URL;

import backend.academy.linktracker.bot.client.ScrapperClient;
import backend.academy.linktracker.bot.dto.bot.BotResponse;
import backend.academy.linktracker.bot.exception.ChatNotExistException;
import backend.academy.linktracker.bot.exception.InvalidRequestParametersException;
import backend.academy.linktracker.bot.exception.LinkAlreadyExistsException;
import backend.academy.linktracker.bot.model.Link;
import backend.academy.linktracker.bot.model.Session;
import backend.academy.linktracker.bot.repository.SessionRepository;
import backend.academy.linktracker.bot.validation.LinkValidationService;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.model.request.InlineKeyboardButton;
import com.pengrad.telegrambot.model.request.InlineKeyboardMarkup;
import java.util.Arrays;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TrackCommandHandler implements CommandHandler {

    private final SessionRepository sessions;
    private final ScrapperClient client;
    private final LinkValidationService validator;

    @Override
    public String command() {
        return "track";
    }

    @Override
    public String description() {
        return "Начать отслеживание ссылки";
    }

    @Override
    public BotResponse handle(Update update) {
        long chatId = update.message().chat().id();
        try {
            client.getLinks(chatId);
        } catch (ChatNotExistException e) {
            return new BotResponse("Чат не зарегистрирован. Используйте /start");
        } catch (Exception e) {
            return new BotResponse("Сервис временно недоступен.");
        }

        sessions.setSession(chatId, new Session(WAITING_FOR_URL, null));
        return new BotResponse("Отправьте ссылку для отслеживания.");
    }

    public BotResponse continueDialog(Update update) {
        String text;
        long chatId;
        if (update.callbackQuery() != null) {
            chatId = update.callbackQuery().maybeInaccessibleMessage().chat().id();
            text = update.callbackQuery().data();
        } else {
            chatId = update.message().chat().id();
            text = update.message().text().trim();
        }
        Session session = sessions.getSession(chatId);

        return switch (session.getState()) {
            case WAITING_FOR_URL -> handleUrl(chatId, session, text);
            case WAITING_FOR_TAGS -> handleTags(chatId, session, text);
            default -> {
                sessions.clearSession(chatId);
                yield new BotResponse("Произошла ошибка состояния. Попробуйте начать заново.");
            }
        };
    }

    private BotResponse handleUrl(long chatId, Session session, String url) {
        if (!validator.isValid(url)) {
            return new BotResponse("Некорректная ссылка или неподдерживаемый сервис. Попробуйте еще раз.");
        }
        session.setState(WAITING_FOR_TAGS);
        session.setUrl(url);
        sessions.setSession(chatId, session);
        return new BotResponse(
                "Ссылка принята. Теперь введите теги через запятую.",
                new InlineKeyboardMarkup(new InlineKeyboardButton("Пропустить").callbackData("Пропустить")));
    }

    private BotResponse handleTags(long chatId, Session session, String tagsText) {
        String url = session.getUrl();
        List<String> tags = (tagsText.isBlank() || tagsText.equals("Пропустить"))
                ? List.of()
                : Arrays.stream(tagsText.split(","))
                        .map(String::trim)
                        .filter(tag -> !tag.isEmpty())
                        .toList();

        Link link = new Link(url, tags, List.of());

        try {
            client.addLink(chatId, link);
            sessions.clearSession(chatId);
            return new BotResponse("Ссылка успешно добавлена для отслеживания!");
        } catch (ChatNotExistException e) {
            return new BotResponse("Чат не зарегистрирован. Используйте /start");
        } catch (LinkAlreadyExistsException e) {
            return new BotResponse("Эта ссылка уже отслеживается");
        } catch (InvalidRequestParametersException e) {
            return new BotResponse("Некорректный тег.");
        } catch (Exception e) {
            return new BotResponse("Сервис временно недоступен.");
        }
    }
}
