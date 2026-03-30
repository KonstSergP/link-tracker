package backend.academy.linktracker.scrapper.client.bot;

import backend.academy.linktracker.scrapper.dto.link.LinkUpdateRequest;

public interface BotClient {
    void sendUpdate(LinkUpdateRequest update);
}
