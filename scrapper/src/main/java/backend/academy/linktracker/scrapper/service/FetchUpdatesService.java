package backend.academy.linktracker.scrapper.service;

import static java.time.ZoneOffset.UTC;

import backend.academy.linktracker.scrapper.client.github.GitHubClient;
import backend.academy.linktracker.scrapper.client.stackoverflow.StackOverflowClient;
import backend.academy.linktracker.scrapper.dto.stackoverflow.StackOverflowResponse.QuestionInfo;
import backend.academy.linktracker.scrapper.dto.stackoverflow.StackOverflowResponse.UpdateItem;
import backend.academy.linktracker.scrapper.model.GitHubRepoInfo;
import backend.academy.linktracker.scrapper.model.StackOverflowQuestionInfo;
import backend.academy.linktracker.scrapper.model.TrackedLink;
import backend.academy.linktracker.scrapper.model.UpdateInfo;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class FetchUpdatesService {

    private final GitHubClient gitHubClient;
    private final StackOverflowClient stackOverflowClient;

    public UpdateInfo checkGitHub(TrackedLink link, GitHubRepoInfo gh) {
        var events = gitHubClient.fetchEvents(gh.owner(), gh.repo());
        if (events == null || events.isEmpty()) return null;

        var latestEvent = events.stream()
                .filter(e -> e.type().equals("IssuesEvent") || e.type().equals("PullRequestEvent"))
                .findFirst()
                .orElse(null);

        if (latestEvent != null && latestEvent.createdAt().isAfter(link.lastUpdate())) {
            String title;
            String bodyPreview;

            if (latestEvent.payload().issue() != null) {
                title = latestEvent.payload().issue().title() != null
                        ? latestEvent.payload().issue().title()
                        : "Issue #" + latestEvent.payload().number();
                bodyPreview = latestEvent.payload().issue().body();
            } else if (latestEvent.payload().pullRequest() != null) {
                title = latestEvent.payload().pullRequest().title();
                if (title == null) {
                    String action = latestEvent.payload().action() != null
                            ? latestEvent.payload().action()
                            : "updated";
                    Integer number = latestEvent.payload().number();

                    title = String.format("Pull Request #%d (%s)", number, action);
                }

                bodyPreview = latestEvent.payload().pullRequest().body();
            } else {
                return null;
            }

            String author = latestEvent.actor().login();
            String formattedMessage =
                    formatGitHubMessage(title, latestEvent.createdAt(), author, latestEvent.type(), bodyPreview);

            return new UpdateInfo(latestEvent.createdAt(), formattedMessage, author);
        }
        return null;
    }

    private String formatGitHubMessage(String title, LocalDateTime createdAt, String author, String type, String body) {
        String eventName = type.equals("IssuesEvent") ? "Issue" : "Pull Request";
        String preview = (body != null && body.length() > 200)
                ? body.substring(0, 200) + "..."
                : body != null ? body : "Нет описания";

        return String.format(
                "Новый %s!%n Создан: %s%n Тема: %s%n Автор: %s%n Превью: %s",
                eventName, createdAt.toString(), title, author, preview);
    }

    public UpdateInfo checkStackOverflow(TrackedLink link, StackOverflowQuestionInfo st) {
        var questionResponse = stackOverflowClient.fetchQuestion(st.questionId());
        if (questionResponse == null || questionResponse.items().isEmpty()) return null;

        QuestionInfo question = questionResponse.items().getFirst();
        List<UpdateItem> allUpdates = new ArrayList<>();

        var answersResponse = stackOverflowClient.fetchAnswers(st.questionId());
        if (answersResponse != null && answersResponse.items() != null) {
            allUpdates.addAll(answersResponse.items());
        }

        var commentsResponse = stackOverflowClient.fetchComments(st.questionId());
        if (commentsResponse != null && commentsResponse.items() != null) {
            allUpdates.addAll(commentsResponse.items());
        }

        var latestUpdate = allUpdates.stream()
                .filter(item -> item.creationDate().isAfter(link.lastUpdate().toInstant(UTC)))
                .max(Comparator.comparing(UpdateItem::creationDate))
                .orElse(null);

        if (latestUpdate != null) {
            String author = latestUpdate.owner().displayName();
            String formattedMessage = formatStackOverflowMessage(
                    question.title(),
                    latestUpdate.creationDate().atZone(UTC).toLocalDateTime(),
                    author,
                    latestUpdate.getType(),
                    latestUpdate.body());

            return new UpdateInfo(question.lastActivityDate().atZone(UTC).toLocalDateTime(), formattedMessage, author);
        }
        return new UpdateInfo(
                question.lastActivityDate().atZone(UTC).toLocalDateTime(),
                "Вопрос '" + question.title() + "' был отредактирован.",
                null);
    }

    private String formatStackOverflowMessage(
            String title, LocalDateTime createdAt, String author, String type, String body) {
        String preview = body.length() > 200 ? body.substring(0, 200) + "..." : body;
        return String.format(
                "Новый %s!%n Создан: %s%n  Вопрос: %s%n Автор: %s%n Превью: %s",
                type, createdAt.toString(), title, author, preview);
    }
}
