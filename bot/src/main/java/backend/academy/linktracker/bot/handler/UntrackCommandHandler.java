package backend.academy.linktracker.bot.handler;

import static backend.academy.linktracker.bot.model.UserState.WAITING_FOR_UNTRACK_URL;
import static org.apache.commons.validator.routines.UrlValidator.ALLOW_ALL_SCHEMES;
import static org.apache.commons.validator.routines.UrlValidator.ALLOW_LOCAL_URLS;

import backend.academy.linktracker.bot.client.ScrapperClient;
import backend.academy.linktracker.bot.dto.BotResponse;
import backend.academy.linktracker.bot.exception.ChatNotExistException;
import backend.academy.linktracker.bot.exception.InvalidRequestParametersException;
import backend.academy.linktracker.bot.exception.LinkNotExistException;
import backend.academy.linktracker.bot.model.Session;
import backend.academy.linktracker.bot.repository.SessionRepository;
import com.pengrad.telegrambot.model.Update;
import lombok.RequiredArgsConstructor;
import org.apache.commons.validator.routines.UrlValidator;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UntrackCommandHandler implements CommandHandler {

    private final SessionRepository sessions;
    private final ScrapperClient client;

    @Override
    public String command() {
        return "untrack";
    }

    @Override
    public String description() {
        return "Прекратить отслеживание ссылки";
    }

    @Override
    public BotResponse handle(Update update) {
        long chatId = update.message().chat().id();
        sessions.setSession(chatId, new Session(WAITING_FOR_UNTRACK_URL, null));
        return new BotResponse("Отправьте ссылку, которую нужно перестать отслеживать.");
    }

    public BotResponse continueDialog(Update update) {
        long chatId = update.message().chat().id();
        String url = update.message().text().trim();

        UrlValidator validator = new UrlValidator(ALLOW_LOCAL_URLS);
        if (!validator.isValid(url)) {
            return new BotResponse("Некорректный формат ссылки. Попробуйте еще раз.");
        }

        try {
            client.removeLink(chatId, url);
        } catch (ChatNotExistException e) {
            return new BotResponse("Чат не зарегистрирован. Используйте /start");
        } catch (LinkNotExistException e) {
            return new BotResponse("Ссылка не отслеживается");
        } catch (InvalidRequestParametersException e) {
            return new BotResponse("Некорректные параметры.");
        } catch (Exception e) {
            return new BotResponse("Сервис временно недоступен.");
        } finally {
            sessions.clearSession(chatId);
        }
        return new BotResponse("Ссылка удалена из отслеживания.");
    }
}
