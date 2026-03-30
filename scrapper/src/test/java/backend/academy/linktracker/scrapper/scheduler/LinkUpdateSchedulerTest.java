package backend.academy.linktracker.scrapper.scheduler;

import static java.time.LocalDateTime.now;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import backend.academy.linktracker.scrapper.client.bot.BotClient;
import backend.academy.linktracker.scrapper.client.github.GitHubClient;
import backend.academy.linktracker.scrapper.client.stackoverflow.StackOverflowClient;
import backend.academy.linktracker.scrapper.dto.github.GitHubRepositoryResponse;
import backend.academy.linktracker.scrapper.dto.link.LinkUpdateRequest;
import backend.academy.linktracker.scrapper.model.TrackedLink;
import backend.academy.linktracker.scrapper.properties.SchedulerProperties;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import backend.academy.linktracker.scrapper.utils.UrlParser;
import java.time.LocalDateTime;
import java.util.List;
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
    private GitHubClient gitHubClient;

    @Mock
    private StackOverflowClient stackOverflowClient;

    @Mock
    private BotClient botClient;

    @Mock
    private UrlParser urlParser;

    @Mock
    private SchedulerProperties schedulerProperties;

    @InjectMocks
    private LinkUpdateScheduler scheduler;

    private final LocalDateTime oldTime = now().minusDays(1);
    private final LocalDateTime newTime = now();

    @BeforeEach
    void setUp() {
        when(schedulerProperties.getInterval()).thenReturn(5000L);
    }

    @Test
    void shouldUpdateGitHubLinkWhenNewCommitArrives() {
        TrackedLink ghLink = new TrackedLink(1L, "https://github.com/user/repo", oldTime, oldTime);
        when(linkRepository.findAllOutdatedLinks(5000L, 100)).thenReturn(List.of(ghLink));
        when(urlParser.parseGitHubUrl(ghLink.url())).thenReturn(new UrlParser.GitHubRepoInfo("user", "repo"));
        when(gitHubClient.fetchRepository("user", "repo")).thenReturn(new GitHubRepositoryResponse(newTime));
        when(linkRepository.findChatIdsByLinkId(1L)).thenReturn(List.of(123L));

        scheduler.updateLinks();

        ArgumentCaptor<LinkUpdateRequest> updateCaptor = ArgumentCaptor.forClass(LinkUpdateRequest.class);
        verify(botClient, times(1)).sendUpdate(updateCaptor.capture());

        LinkUpdateRequest sentUpdate = updateCaptor.getValue();
        assertThat(sentUpdate.id()).isEqualTo(1L);
        assertThat(sentUpdate.description()).contains("произошло обновление");
        verify(linkRepository, times(1)).updateTimestamps(eq(ghLink.id()), any(), eq(newTime));
    }

    @Test
    void shouldNotSendUpdateWhenGitHubLinkHasNoChanges() {
        TrackedLink ghLink = new TrackedLink(1L, "https://github.com/user/repo", newTime, oldTime);
        when(linkRepository.findAllOutdatedLinks(5000L, 100)).thenReturn(List.of(ghLink));
        when(urlParser.parseGitHubUrl(ghLink.url())).thenReturn(new UrlParser.GitHubRepoInfo("user", "repo"));
        when(gitHubClient.fetchRepository("user", "repo")).thenReturn(new GitHubRepositoryResponse(newTime));

        scheduler.updateLinks();

        verify(botClient, never()).sendUpdate(any());
        verify(linkRepository, times(1)).updateTimestamps(eq(ghLink.id()), any(), eq(newTime));
    }

    @Test
    void shouldContinueProcessingIfOneLinkThrowsException() {
        TrackedLink badLink = new TrackedLink(1L, "bad-url", oldTime, oldTime);
        TrackedLink goodLink = new TrackedLink(2L, "https://github.com/user/repo", oldTime, oldTime);
        when(linkRepository.findAllOutdatedLinks(anyLong(), anyInt())).thenReturn(List.of(badLink, goodLink));
        when(urlParser.parseGitHubUrl("bad-url")).thenThrow(new RuntimeException("Bad URL"));
        when(linkRepository.findChatIdsByLinkId(2L)).thenReturn(List.of(123L));

        when(urlParser.parseGitHubUrl(goodLink.url())).thenReturn(new UrlParser.GitHubRepoInfo("user", "repo"));
        when(gitHubClient.fetchRepository("user", "repo")).thenReturn(new GitHubRepositoryResponse(newTime));

        scheduler.updateLinks();

        verify(botClient, times(1)).sendUpdate(any());
        verify(linkRepository, times(1)).updateTimestamps(eq(goodLink.id()), any(), eq(newTime));
    }
}
