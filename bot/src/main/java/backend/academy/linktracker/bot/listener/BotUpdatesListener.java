package backend.academy.linktracker.bot.listener;

import static java.util.stream.Collectors.toMap;

import backend.academy.linktracker.bot.command.CommandHandler;
import backend.academy.linktracker.bot.command.UnknownCommandHandler;
import backend.academy.linktracker.bot.dto.BotResponse;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.UpdatesListener;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.SendMessage;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class BotUpdatesListener implements UpdatesListener {

    private final TelegramBot bot;
    private final Map<String, CommandHandler> commands;
    private final UnknownCommandHandler unknownCommandHandler;

    public BotUpdatesListener(
            TelegramBot bot, List<CommandHandler> handlers, UnknownCommandHandler unknownCommandHandler) {
        this.bot = bot;
        this.commands = handlers.stream().collect(toMap(h -> "/" + h.command(), h -> h));
        this.unknownCommandHandler = unknownCommandHandler;
    }

    @Override
    public int process(List<Update> updates) {
        for (Update update : updates) {
            if (update.message() != null && update.message().text() != null) {
                String text = update.message().text();

                BotResponse response;
                var handler = commands.get(text);

                if (handler != null) {
                    response = handler.handle(update);
                } else {
                    response = unknownCommandHandler.handle(update);
                }

                SendMessage sendMessage =
                        new SendMessage(update.message().chat().id().longValue(), response.text());
                bot.execute(sendMessage);
            }
        }
        return CONFIRMED_UPDATES_ALL;
    }
}
