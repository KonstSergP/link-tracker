package backend.academy.linktracker.scrapper.scheduler;

import static java.time.LocalDateTime.now;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import backend.academy.linktracker.scrapper.client.bot.BotClient;
import backend.academy.linktracker.scrapper.dto.link.LinkUpdateRequest;
import backend.academy.linktracker.scrapper.model.GitHubRepoInfo;
import backend.academy.linktracker.scrapper.model.TrackedLink;
import backend.academy.linktracker.scrapper.model.UpdateInfo;
import backend.academy.linktracker.scrapper.properties.SchedulerProperties;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import backend.academy.linktracker.scrapper.service.FetchUpdatesService;
import backend.academy.linktracker.scrapper.service.UpdateProcessorService;
import backend.academy.linktracker.scrapper.utils.UrlParser;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LinkUpdateSchedulerTest {

    @Mock
    private LinkRepository linkRepository;

    @Mock
    private BotClient botClient;

    @Mock
    private UrlParser urlParser;

    @Mock
    private SchedulerProperties schedulerProperties;

    @Mock
    private FetchUpdatesService updatesService;

    @Mock
    private UpdateProcessorService updateProcessor;

    @InjectMocks
    private LinkUpdateScheduler scheduler;

    private final LocalDateTime oldTime = now().minusDays(1);
    private final LocalDateTime newTime = now();

    @BeforeEach
    void setUp() {
        when(schedulerProperties.getInterval()).thenReturn(5000L);
        when(schedulerProperties.getBatchSize()).thenReturn(100);
        when(schedulerProperties.getThreadCount()).thenReturn(2);
        scheduler.init();
    }

    @AfterEach
    void tearDown() {
        scheduler.destroy();
    }

    @Test
    void shouldUpdateLinkWhenNewUpdateArrives() {
        TrackedLink ghLink = new TrackedLink(1L, "https://github.com/user/repo", oldTime, oldTime);
        GitHubRepoInfo ghInfo = new GitHubRepoInfo("user", "repo");
        UpdateInfo expectedUpdate = new UpdateInfo(newTime, "Новый Issue!");

        when(linkRepository.findAllOutdatedLinks(5000L, 100)).thenReturn(List.of(ghLink));
        when(urlParser.parseGitHubUrl(ghLink.url())).thenReturn(ghInfo);
        when(updatesService.checkGitHub(ghLink, ghInfo)).thenReturn(expectedUpdate);

        scheduler.updateLinks();

        ArgumentCaptor<TrackedLink> linkCaptor = ArgumentCaptor.forClass(TrackedLink.class);
        ArgumentCaptor<UpdateInfo> updateCaptor = ArgumentCaptor.forClass(UpdateInfo.class);
        verify(updateProcessor, times(1)).processUpdateAndNotify(linkCaptor.capture(), updateCaptor.capture(), any());
        TrackedLink updatedLink = linkCaptor.getValue();
        UpdateInfo sentUpdate = updateCaptor.getValue();

        assertThat(updatedLink.id()).isEqualTo(1L);
        assertThat(sentUpdate.description()).contains("Issue");
    }

    @Test
    void shouldNotSendUpdateWhenLinkHasNoChanges() {
        TrackedLink ghLink = new TrackedLink(1L, "https://github.com/user/repo", newTime, oldTime);
        GitHubRepoInfo ghInfo = new GitHubRepoInfo("user", "repo");

        when(linkRepository.findAllOutdatedLinks(5000L, 100)).thenReturn(List.of(ghLink));
        when(urlParser.parseGitHubUrl(ghLink.url())).thenReturn(ghInfo);
        when(updatesService.checkGitHub(ghLink, ghInfo)).thenReturn(null);

        scheduler.updateLinks();

        verify(updateProcessor, times(1)).processNoUpdate(eq(ghLink), any());
    }

    @Test
    void shouldContinueProcessingIfOneLinkThrowsException() {
        TrackedLink badLink = new TrackedLink(1L, "bad-url", oldTime, oldTime);
        TrackedLink goodLink = new TrackedLink(2L, "https://github.com/user/repo", oldTime, oldTime);
        GitHubRepoInfo ghInfo = new GitHubRepoInfo("user", "repo");
        UpdateInfo goodUpdate = new UpdateInfo(newTime, "Good update");

        when(linkRepository.findAllOutdatedLinks(anyLong(), anyInt())).thenReturn(List.of(badLink, goodLink));
        when(urlParser.parseGitHubUrl("bad-url")).thenThrow(new RuntimeException("Bad URL"));

        when(urlParser.parseGitHubUrl(goodLink.url())).thenReturn(ghInfo);
        when(updatesService.checkGitHub(goodLink, ghInfo)).thenReturn(goodUpdate);
        when(linkRepository.findChatIdsByLinkId(any())).thenReturn(List.of(123L));

        scheduler.updateLinks();

        verify(updateProcessor, times(1)).processUpdateAndNotify(eq(goodLink), eq(goodUpdate), any());
    }
}
