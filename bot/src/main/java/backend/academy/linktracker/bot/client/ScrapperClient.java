package backend.academy.linktracker.bot.client;

import backend.academy.linktracker.bot.dto.AddLinkRequest;
import backend.academy.linktracker.bot.dto.RemoveLinkRequest;
import backend.academy.linktracker.bot.model.Link;
import java.util.List;

public interface ScrapperClient {

    void registerChat(long chatId);

    void removeChat(long chatId);

    List<Link> getLinks(long chatId, String tag);

    void addLink(long chatId, AddLinkRequest request);

    void removeLink(long chatId, RemoveLinkRequest request);
}
