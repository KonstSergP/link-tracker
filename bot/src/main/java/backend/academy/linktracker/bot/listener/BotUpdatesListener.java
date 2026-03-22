package backend.academy.linktracker.bot.listener;

import backend.academy.linktracker.bot.handler.StateHandler;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.UpdatesListener;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.AnswerCallbackQuery;
import com.pengrad.telegrambot.request.SendMessage;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BotUpdatesListener implements UpdatesListener {

    private final TelegramBot bot;
    private final StateHandler stateHandler;

    @Override
    public int process(List<Update> updates) {
        for (Update update : updates) {
            if ((update.message() == null || update.message().text() == null) && update.callbackQuery() == null) {
                continue;
            }
            long chatId;
            if (update.callbackQuery() != null) {
                chatId =
                        update.callbackQuery().maybeInaccessibleMessage().chat().id();
                bot.execute(new AnswerCallbackQuery(update.callbackQuery().id()));
            } else {
                chatId = update.message().chat().id();
            }
            try {
                var response = stateHandler.handle(update);

                var msg = new SendMessage(chatId, response.text());
                if (response.keyboard() != null) {
                    msg.replyMarkup(response.keyboard());
                }
                bot.execute(msg);
            } catch (Exception e) {
                bot.execute(new SendMessage(chatId, "Произошла внутренняя ошибка. Попробуйте позже."));
            }
        }
        return CONFIRMED_UPDATES_ALL;
    }
}
