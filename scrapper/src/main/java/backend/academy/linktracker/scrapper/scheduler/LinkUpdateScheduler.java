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
                var gh = urlParser.parseGitHubUrl(link.getUrl());
                if (gh != null) {
                    var response = gitHubClient.fetchRepository(gh.owner(), gh.repo());
                    if (response != null && response.updatedAt().isAfter(link.getLastUpdate())) {
                        link.setLastUpdate(response.updatedAt());
                        String description = "В репозитории " + gh.owner() + "/" + gh.repo() + " произошло обновление!";
                        botClient.sendUpdate(
                                new LinkUpdate(link.getId(), link.getUrl(), description, link.getChatIds()));
                    }
                } else {
                    var st = urlParser.parseStackOverflowUrl(link.getUrl());
                    if (st != null) {
                        var response = stackOverflowClient.fetchQuestion(st.questionId());
                        if (response != null && response.lastActivityDate().isAfter(link.getLastUpdate())) {
                            link.setLastUpdate(response.lastActivityDate());
                            String description = "В вопросе на StackOverflow появилась новая активность!";
                            botClient.sendUpdate(
                                    new LinkUpdate(link.getId(), link.getUrl(), description, link.getChatIds()));
                        }
                    }
                }
            } catch (Exception e) {
                log.warn("Ошибка при проверке обновлений для ссылки {}: {}", link.getUrl(), e.getMessage());
            } finally {
                link.setLastCheck(now());
                linkRepository.save(link);
            }
        }
    }
}
