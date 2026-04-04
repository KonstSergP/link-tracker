package backend.academy.linktracker.scrapper.client.github;

import backend.academy.linktracker.scrapper.dto.github.GitHubEventResponse;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class GitHubClient {

    private final RestClient client;

    public GitHubClient(@Qualifier("github") RestClient client) {
        this.client = client;
    }

    public List<GitHubEventResponse> fetchEvents(String owner, String repo) {
        return client.get()
                .uri("/repos/{owner}/{repo}/events", owner, repo)
                .retrieve()
                .body(new ParameterizedTypeReference<>() {});
    }
}
