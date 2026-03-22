package backend.academy.linktracker.scrapper.scheduler;


import backend.academy.linktracker.scrapper.client.BotClient;
import backend.academy.linktracker.scrapper.client.GitHubClient;
import backend.academy.linktracker.scrapper.client.StackOverflowClient;
import backend.academy.linktracker.scrapper.dto.LinkUpdate;
import backend.academy.linktracker.scrapper.model.TrackedLink;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import backend.academy.linktracker.scrapper.utils.UrlParser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

import static java.time.LocalDateTime.now;

@Slf4j
@Component
@RequiredArgsConstructor
public class LinkUpdateScheduler {

    @Value("${app.scheduler.interval}")
    private long intervalMillis;

    private final LinkRepository linkRepository;
    private final GitHubClient gitHubClient;
    private final StackOverflowClient stackOverflowClient;
    private final BotClient botClient;
    private final UrlParser urlParser;

    @Scheduled(fixedDelayString = "${app.scheduler.interval}")
    public void updateLinks() {
        List<TrackedLink> linksToCheck = linkRepository.findAllOutdatedLinks(intervalMillis, 100);

        for (var link : linksToCheck) {
            try {
                LocalDateTime newUpdateTime = null;
                String description = null;
                
                var gh = urlParser.parseGitHubUrl(link.url());
                if (gh != null) {
                    var response = gitHubClient.fetchRepository(gh.owner(), gh.repo());
                    if (response != null && response.updatedAt().isAfter(link.lastUpdate())) {
                        newUpdateTime = response.updatedAt();
                        description = "В репозитории " + gh.owner() + "/" + gh.repo() + " произошло обновление!";
                    }
                } else {
                    var st = urlParser.parseStackOverflowUrl(link.url());
                    if (st != null) {
                        var response = stackOverflowClient.fetchQuestion(st.questionId());
                        if (response != null && response.lastActivityDate().isAfter(link.lastUpdate())) {
                            newUpdateTime = response.lastActivityDate();
                            description = "В вопросе на StackOverflow появилась новая активность!";
                        }
                    }
                }

                if (newUpdateTime != null) {
                    List<Long> chatIds = linkRepository.findChatIdsByLinkId(link.id());
                    if (!chatIds.isEmpty()) {
                        botClient.sendUpdate(new LinkUpdate(link.id(), link.url(), description, chatIds));
                    }
                    linkRepository.updateTimestamps(link.id(), now(), newUpdateTime);
                } else {
                    linkRepository.updateTimestamps(link.id(), now(), link.lastUpdate());
                }
            } catch (Exception e) {
                log.warn("Ошибка при проверке обновлений для ссылки {}: {}", link.url(), e.getMessage());
            }
        }
    }
}
