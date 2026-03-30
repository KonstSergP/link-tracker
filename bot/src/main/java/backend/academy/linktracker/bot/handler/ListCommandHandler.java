package backend.academy.linktracker.bot.handler;

import backend.academy.linktracker.bot.client.ScrapperClient;
import backend.academy.linktracker.bot.dto.bot.BotResponse;
import backend.academy.linktracker.bot.exception.ChatNotExistException;
import backend.academy.linktracker.bot.exception.InvalidRequestParametersException;
import backend.academy.linktracker.bot.model.Link;
import com.pengrad.telegrambot.model.Update;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ListCommandHandler implements CommandHandler {

    private final ScrapperClient client;

    @Override
    public String command() {
        return "list";
    }

    @Override
    public String description() {
        return "Вывести список отслеживаемых ссылок";
    }

    @Override
    public BotResponse handle(Update update) {
        long chatId = update.message().chat().id();
        String text = update.message().text();

        String[] parts = text.trim().split("\\s+");
        String tag = parts.length > 1 ? parts[1] : null;

        try {
            var links = client.getLinks(chatId);
            if (tag != null) {
                links = links.stream().filter(l -> l.tags().contains(tag)).toList();
            }
            return new BotResponse(formatLinks(links));
        } catch (ChatNotExistException e) {
            return new BotResponse("Чат не зарегистрирован. Используйте /start");
        } catch (InvalidRequestParametersException e) {
            return new BotResponse("Некорректный тег.");
        } catch (Exception e) {
            return new BotResponse("Сервис временно недоступен.");
        }
    }

    private String formatLinks(List<Link> links) {
        if (links.isEmpty()) {
            return "Ссылок нет.";
        }
        StringBuilder sb = new StringBuilder();

        for (int i = 0; i < links.size(); i++) {
            Link link = links.get(i);

            sb.append(i + 1).append(". ").append(link.url()).append("\n");
            if (!link.tags().isEmpty())
                sb.append("   tags: ").append(formatList(link.tags())).append("\n");
            if (!link.filters().isEmpty())
                sb.append("   filters: ").append(formatList(link.filters())).append("\n");
        }
        return sb.toString();
    }

    private String formatList(List<String> list) {
        return (list == null || list.isEmpty()) ? "-" : String.join(", ", list);
    }
}
