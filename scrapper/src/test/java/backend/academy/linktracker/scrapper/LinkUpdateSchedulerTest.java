package backend.academy.linktracker.scrapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.util.ReflectionTestUtils.setField;

import backend.academy.linktracker.scrapper.client.BotClient;
import backend.academy.linktracker.scrapper.client.GitHubClient;
import backend.academy.linktracker.scrapper.client.StackOverflowClient;
import backend.academy.linktracker.scrapper.dto.GitHubRepositoryResponse;
import backend.academy.linktracker.scrapper.dto.LinkUpdate;
import backend.academy.linktracker.scrapper.model.TrackedLink;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import backend.academy.linktracker.scrapper.scheduler.LinkUpdateScheduler;
import backend.academy.linktracker.scrapper.utils.UrlParser;
import java.time.OffsetDateTime;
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

    @InjectMocks
    private LinkUpdateScheduler scheduler;

    private final OffsetDateTime oldTime = OffsetDateTime.now().minusDays(1);
    private final OffsetDateTime newTime = OffsetDateTime.now();

    @BeforeEach
    void setUp() {
        setField(scheduler, "intervalMillis", 5000L);
    }

    @Test
    void shouldUpdateGitHubLinkWhenNewCommitArrives() {
        TrackedLink ghLink = new TrackedLink(1L, "https://github.com/user/repo", oldTime, oldTime);
        when(linkRepository.findAllOutdatedLinks(5000L)).thenReturn(List.of(ghLink));
        when(urlParser.parseGitHubUrl(ghLink.getUrl())).thenReturn(new UrlParser.GitHubRepoInfo("user", "repo"));
        when(gitHubClient.fetchRepository("user", "repo")).thenReturn(new GitHubRepositoryResponse(newTime));

        scheduler.updateLinks();

        ArgumentCaptor<LinkUpdate> updateCaptor = ArgumentCaptor.forClass(LinkUpdate.class);
        verify(botClient, times(1)).sendUpdate(updateCaptor.capture());

        LinkUpdate sentUpdate = updateCaptor.getValue();
        assertThat(sentUpdate.id()).isEqualTo(1L);
        assertThat(sentUpdate.description()).contains("произошло обновление");

        assertThat(ghLink.getLastUpdate()).isEqualTo(newTime);
        verify(linkRepository, times(1)).save(ghLink);
    }

    @Test
    void shouldNotSendUpdateWhenGitHubLinkHasNoChanges() {
        TrackedLink ghLink = new TrackedLink(1L, "https://github.com/user/repo", newTime, oldTime);
        when(linkRepository.findAllOutdatedLinks(5000L)).thenReturn(List.of(ghLink));
        when(urlParser.parseGitHubUrl(ghLink.getUrl())).thenReturn(new UrlParser.GitHubRepoInfo("user", "repo"));
        when(gitHubClient.fetchRepository("user", "repo")).thenReturn(new GitHubRepositoryResponse(newTime));

        scheduler.updateLinks();

        verify(botClient, never()).sendUpdate(any());
        verify(linkRepository, times(1)).save(ghLink);
    }

    @Test
    void shouldContinueProcessingIfOneLinkThrowsException() {
        TrackedLink badLink = new TrackedLink(1L, "bad-url", oldTime, oldTime);
        TrackedLink goodLink = new TrackedLink(2L, "https://github.com/user/repo", oldTime, oldTime);
        when(linkRepository.findAllOutdatedLinks(anyLong())).thenReturn(List.of(badLink, goodLink));
        when(urlParser.parseGitHubUrl("bad-url")).thenThrow(new RuntimeException("Bad URL"));

        when(urlParser.parseGitHubUrl(goodLink.getUrl())).thenReturn(new UrlParser.GitHubRepoInfo("user", "repo"));
        when(gitHubClient.fetchRepository("user", "repo")).thenReturn(new GitHubRepositoryResponse(newTime));

        scheduler.updateLinks();

        verify(botClient, times(1)).sendUpdate(any());
        verify(linkRepository, times(1)).save(badLink);
        verify(linkRepository, times(1)).save(goodLink);
    }
}
