package backend.academy.linktracker.bot.client;

import backend.academy.linktracker.bot.model.Link;
import java.util.List;

public interface ScrapperClient {

    void registerChat(long chatId);

    void removeChat(long chatId);

    List<Link> getLinks(long chatId);

    void addLink(long chatId, Link link);

    void removeLink(long chatId, String url);
}
