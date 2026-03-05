package backend.academy.linktracker.bot.listener;

import backend.academy.linktracker.bot.handler.StateHandler;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.UpdatesListener;
import com.pengrad.telegrambot.model.Update;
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
            if (update.message() == null || update.message().text() == null) {
                continue;
            }
            var response = stateHandler.handle(update);
            var sendMessage = new SendMessage(update.message().chat().id().longValue(), response.text());
            bot.execute(sendMessage);
        }
        return CONFIRMED_UPDATES_ALL;
    }
}
