package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.client.bot.BotClient;
import backend.academy.linktracker.scrapper.dto.link.LinkUpdateRequest;
import backend.academy.linktracker.scrapper.model.TrackedLink;
import backend.academy.linktracker.scrapper.model.UpdateInfo;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UpdateProcessorService {

    private final LinkRepository linkRepository;
    private final BotClient botClient;

    @Transactional
    public void processUpdateAndNotify(TrackedLink link, UpdateInfo updateInfo, LocalDateTime checkTime) {
        linkRepository.updateTimestamps(link.id(), checkTime, updateInfo.newUpdateTime());

        List<Long> chatIds = linkRepository.findChatIdsByLinkId(link.id());
        if (!chatIds.isEmpty()) {
            LinkUpdateRequest request = new LinkUpdateRequest(
                    link.id(), link.url(), updateInfo.description(), updateInfo.author(), chatIds);
            botClient.sendUpdate(request);
        }
    }

    @Transactional
    public void processNoUpdate(TrackedLink link, LocalDateTime checkTime) {
        linkRepository.updateTimestamps(link.id(), checkTime, link.lastUpdate());
    }
}
