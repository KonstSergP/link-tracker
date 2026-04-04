package backend.academy.linktracker.scrapper.service;

import static java.time.ZoneOffset.UTC;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.scrapper.client.github.GitHubClient;
import backend.academy.linktracker.scrapper.client.stackoverflow.StackOverflowClient;
import backend.academy.linktracker.scrapper.dto.github.GitHubEventResponse;
import backend.academy.linktracker.scrapper.dto.github.GitHubEventResponse.Actor;
import backend.academy.linktracker.scrapper.dto.github.GitHubEventResponse.ItemInfo;
import backend.academy.linktracker.scrapper.dto.github.GitHubEventResponse.Payload;
import backend.academy.linktracker.scrapper.dto.stackoverflow.StackOverflowResponse;
import backend.academy.linktracker.scrapper.dto.stackoverflow.StackOverflowResponse.Owner;
import backend.academy.linktracker.scrapper.dto.stackoverflow.StackOverflowResponse.QuestionInfo;
import backend.academy.linktracker.scrapper.dto.stackoverflow.StackOverflowResponse.UpdateItem;
import backend.academy.linktracker.scrapper.model.GitHubRepoInfo;
import backend.academy.linktracker.scrapper.model.StackOverflowQuestionInfo;
import backend.academy.linktracker.scrapper.model.TrackedLink;
import backend.academy.linktracker.scrapper.model.UpdateInfo;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class FetchUpdatesServiceTest {

    @Mock
    private GitHubClient gitHubClient;

    @Mock
    private StackOverflowClient stackOverflowClient;

    @InjectMocks
    private FetchUpdatesService updatesService;

    @Test
    void checkGitHub_shouldReturnFormattedMessage_whenNewIssueArrives() {
        TrackedLink link = new TrackedLink(1L, "url", LocalDateTime.parse("2024-01-01T10:00:00"), null);
        GitHubRepoInfo ghInfo = new GitHubRepoInfo("owner", "repo");

        var eventTime = LocalDateTime.parse("2024-01-02T10:00:00");
        var issue = new ItemInfo("Bug Title", "Bug Body");
        var payload = new Payload(issue, null, null, null);
        var event = new GitHubEventResponse("IssuesEvent", new Actor("Me"), eventTime, payload);
        when(gitHubClient.fetchEvents("owner", "repo")).thenReturn(List.of(event));

        UpdateInfo result = updatesService.checkGitHub(link, ghInfo);

        assertThat(result).isNotNull();
        assertThat(result.newUpdateTime()).isEqualTo(eventTime);
        assertThat(result.description())
                .contains("Issue")
                .contains("Me")
                .contains("Bug Title")
                .contains("Bug Body");
    }

    @Test
    void checkGitHub_shouldReturnNull_whenNoNewEvents() {
        var link = new TrackedLink(1L, "url", LocalDateTime.parse("2024-01-02T10:00:00"), null);
        var ghInfo = new GitHubRepoInfo("owner", "repo");
        var oldEventTime = LocalDateTime.parse("2024-01-01T10:00:00");
        var event = new GitHubEventResponse("IssuesEvent", null, oldEventTime, null);

        when(gitHubClient.fetchEvents("owner", "repo")).thenReturn(List.of(event));

        var result = updatesService.checkGitHub(link, ghInfo);

        assertThat(result).isNull();
    }

    @Test
    void checkStackOverflow_shouldReturnNewAnswerMessage() {
        var lastUpdate = LocalDateTime.parse("2024-01-01T10:00:00");
        var link = new TrackedLink(1L, "url", lastUpdate, null);
        var stInfo = new StackOverflowQuestionInfo(123L);

        var newActivityTime = lastUpdate.plusDays(1).toInstant(UTC);
        var question = new QuestionInfo("How to Java?", newActivityTime);
        when(stackOverflowClient.fetchQuestion(123L)).thenReturn(new StackOverflowResponse<>(List.of(question)));

        UpdateItem newAnswer = new UpdateItem(new Owner("Me"), newActivityTime, "Use Spring", 999L);
        when(stackOverflowClient.fetchAnswers(123L)).thenReturn(new StackOverflowResponse<>(List.of(newAnswer)));
        when(stackOverflowClient.fetchComments(123L)).thenReturn(new StackOverflowResponse<>(List.of()));

        UpdateInfo result = updatesService.checkStackOverflow(link, stInfo);

        assertThat(result).isNotNull();
        assertThat(result.description()).contains("How to Java?").contains("Me").contains("Use Spring");
    }
}
