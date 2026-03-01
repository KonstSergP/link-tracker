package backend.academy.linktracker.bot.command;

import static java.util.stream.Collectors.joining;

import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.SendMessage;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class HelpCommandHandler implements CommandHandler {

    private final List<CommandHandler> handlers;

    public HelpCommandHandler(List<CommandHandler> handlers) {
        this.handlers = new ArrayList<>(handlers);
        this.handlers.add(this);
    }

    @Override
    public String command() {
        return "help";
    }

    @Override
    public String description() {
        return "Показать список команд";
    }

    @Override
    public SendMessage handle(Update update) {
        long chatId = update.message().chat().id();

        String commandsList = handlers.stream()
                .map(h -> "/" + h.command() + " - " + h.description())
                .collect(joining("\n"));

        String responseText = "Доступные команды:\n" + commandsList;
        return new SendMessage(chatId, responseText);
    }
}
