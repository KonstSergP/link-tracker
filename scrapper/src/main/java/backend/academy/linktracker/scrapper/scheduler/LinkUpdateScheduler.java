package backend.academy.linktracker.scrapper.scheduler;

import static java.time.LocalDateTime.now;

import backend.academy.linktracker.scrapper.client.bot.BotClient;
import backend.academy.linktracker.scrapper.client.github.GitHubClient;
import backend.academy.linktracker.scrapper.client.stackoverflow.StackOverflowClient;
import backend.academy.linktracker.scrapper.dto.link.LinkUpdateRequest;
import backend.academy.linktracker.scrapper.model.TrackedLink;
import backend.academy.linktracker.scrapper.properties.SchedulerProperties;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import backend.academy.linktracker.scrapper.utils.UrlParser;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class LinkUpdateScheduler {

    private final SchedulerProperties schedulerProperties;
    private final LinkRepository linkRepository;
    private final GitHubClient gitHubClient;
    private final StackOverflowClient stackOverflowClient;
    private final BotClient botClient;
    private final UrlParser urlParser;

    private record UpdateInfo(LocalDateTime newUpdateTime, String description) {}

    @Scheduled(fixedDelayString = "${app.scheduler.interval}")
    public void updateLinks() {
        List<TrackedLink> linksToCheck = linkRepository.findAllOutdatedLinks(schedulerProperties.getInterval(), 100);

        for (var link : linksToCheck) {
            try {
                processLink(link);
            } catch (Exception e) {
                log.warn("Ошибка при проверке обновлений для ссылки {}: {}", link.url(), e.getMessage());
            }
        }
    }

    private void processLink(TrackedLink link) {
        UpdateInfo updateInfo = null;

        var gh = urlParser.parseGitHubUrl(link.url());
        if (gh != null) {
            updateInfo = checkGitHub(link, gh);
        } else {
            var st = urlParser.parseStackOverflowUrl(link.url());
            if (st != null) {
                updateInfo = checkStackOverflow(link, st);
            }
        }

        if (updateInfo != null) {
            notifySubscribers(link, updateInfo);
            linkRepository.updateTimestamps(link.id(), now(), updateInfo.newUpdateTime());
        } else {
            linkRepository.updateTimestamps(link.id(), now(), link.lastUpdate());
        }
    }

    private void notifySubscribers(TrackedLink link, UpdateInfo updateInfo) {
        List<Long> chatIds = linkRepository.findChatIdsByLinkId(link.id());
        if (!chatIds.isEmpty()) {
            botClient.sendUpdate(new LinkUpdateRequest(link.id(), link.url(), updateInfo.description(), chatIds));
        }
    }

    private UpdateInfo checkGitHub(TrackedLink link, UrlParser.GitHubRepoInfo gh) {
        var response = gitHubClient.fetchRepository(gh.owner(), gh.repo());
        if (response != null
                && (link.lastUpdate() == null || response.updatedAt().isAfter(link.lastUpdate()))) {
            String description = "В репозитории " + gh.owner() + "/" + gh.repo() + " произошло обновление!";
            return new UpdateInfo(response.updatedAt(), description);
        }
        return null;
    }

    private UpdateInfo checkStackOverflow(TrackedLink link, UrlParser.StackOverflowQuestionInfo st) {
        var response = stackOverflowClient.fetchQuestion(st.questionId());
        if (response != null
                && (link.lastUpdate() == null || response.lastActivityDate().isAfter(link.lastUpdate()))) {
            String description = "В вопросе на StackOverflow появилась новая активность!";
            return new UpdateInfo(response.lastActivityDate(), description);
        }
        return null;
    }
}
