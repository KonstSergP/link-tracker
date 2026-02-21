package backend.academy.linktracker.bot.configuration;

import backend.academy.linktracker.bot.command.CommandHandler;
import backend.academy.linktracker.bot.listener.BotUpdatesListener;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.model.BotCommand;
import com.pengrad.telegrambot.request.SetMyCommands;
import java.util.List;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@Profile("!test")
public class BotInitializer {

    private final TelegramBot bot;
    private final BotUpdatesListener listener;
    private final List<CommandHandler> commands;

    public BotInitializer(TelegramBot bot, BotUpdatesListener listener, List<CommandHandler> commands) {
        this.bot = bot;
        this.listener = listener;
        this.commands = commands;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void init() {
        setupListener();
        setupBotCommands();
    }

    public void setupListener() {
        bot.setUpdatesListener(listener);
    }

    public void setupBotCommands() {
        var arr = commands.stream()
                .map(c -> new BotCommand(c.command(), c.description()))
                .toArray(BotCommand[]::new);
        SetMyCommands request = new SetMyCommands(arr);
        bot.execute(request);
    }
}
