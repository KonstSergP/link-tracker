package backend.academy.linktracker.scrapper.scheduler;

import backend.academy.linktracker.scrapper.client.bot.BotClient;
import backend.academy.linktracker.scrapper.dto.link.LinkUpdateRequest;
import backend.academy.linktracker.scrapper.model.TrackedLink;
import backend.academy.linktracker.scrapper.model.UpdateInfo;
import backend.academy.linktracker.scrapper.properties.SchedulerProperties;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import backend.academy.linktracker.scrapper.service.FetchUpdatesService;
import backend.academy.linktracker.scrapper.utils.UrlParser;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static java.time.LocalDateTime.now;
import static java.util.concurrent.CompletableFuture.allOf;
import static java.util.concurrent.CompletableFuture.runAsync;

@Slf4j
@Component
@RequiredArgsConstructor
public class LinkUpdateScheduler {

    private final SchedulerProperties schedulerProperties;
    private final LinkRepository linkRepository;
    private final BotClient botClient;
    private final UrlParser urlParser;
    private final FetchUpdatesService updatesService;
    private ExecutorService executorService;

    @PostConstruct
    public void init() {
        this.executorService = Executors.newFixedThreadPool(schedulerProperties.getThreadCount());
    }

    @PreDestroy
    public void destroy() {
        executorService.shutdown();
    }

    @Scheduled(fixedDelayString = "${app.scheduler.interval}")
    public void updateLinks() {
        List<TrackedLink> linksToCheck = linkRepository.findAllOutdatedLinks(
                schedulerProperties.getInterval(), schedulerProperties.getBatchSize());

        var futures = linksToCheck.stream()
                .map(link -> runAsync(
                        () -> {
                            try {
                                processLink(link);
                            } catch (Exception e) {
                                log.error("Ошибка обработки ссылки ID {}: {}", link.id(), e.getMessage());
                                List<Long> chatIds = linkRepository.findChatIdsByLinkId(link.id());
                                String errorMsg = "Ошибка при проверке обновлений для ссылки: " + link.url();
                                botClient.sendUpdate(new LinkUpdateRequest(link.id(), link.url(), errorMsg, chatIds));
                            }
                        },
                        executorService))
                .toArray(CompletableFuture[]::new);
        allOf(futures).join();
    }

    private void processLink(TrackedLink link) {
        var updateInfo = checkLink(link);
        if (updateInfo != null) {
            notifySubscribers(link, updateInfo);
            linkRepository.updateTimestamps(link.id(), now(), updateInfo.newUpdateTime());
        } else {
            linkRepository.updateTimestamps(link.id(), now(), link.lastUpdate());
        }
    }

    private UpdateInfo checkLink(TrackedLink link) {
        var gh = urlParser.parseGitHubUrl(link.url());
        if (gh != null) {
            return updatesService.checkGitHub(link, gh);
        }
        var st = urlParser.parseStackOverflowUrl(link.url());
        if (st != null) {
            return updatesService.checkStackOverflow(link, st);
        }
        return null;
    }

    private void notifySubscribers(TrackedLink link, UpdateInfo updateInfo) {
        List<Long> chatIds = linkRepository.findChatIdsByLinkId(link.id());
        if (!chatIds.isEmpty()) {
            botClient.sendUpdate(new LinkUpdateRequest(link.id(), link.url(), updateInfo.description(), chatIds));
        }
    }
}
