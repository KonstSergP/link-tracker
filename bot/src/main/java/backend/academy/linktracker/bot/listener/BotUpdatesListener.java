package backend.academy.linktracker.bot.listener;

import static java.util.stream.Collectors.toMap;

import backend.academy.linktracker.bot.command.CommandHandler;
import backend.academy.linktracker.bot.command.UnknownCommandHandler;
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
        this.commands = handlers.stream().collect(toMap(CommandHandler::command, h -> h));
        this.unknownCommandHandler = unknownCommandHandler;
    }

    @Override
    public int process(List<Update> updates) {
        for (Update update : updates) {
            if (update.message() != null && update.message().text() != null) {
                String text = update.message().text();

                SendMessage request;
                var handler = commands.get(text);

                if (handler != null) {
                    request = handler.handle(update);
                } else {
                    request = unknownCommandHandler.handle(update);
                }
                bot.execute(request);
            }
        }
        return CONFIRMED_UPDATES_ALL;
    }
}
