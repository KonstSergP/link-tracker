package backend.academy.linktracker.scrapper.client.github;

import backend.academy.linktracker.scrapper.dto.github.GitHubRepositoryResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class GitHubClient {

    private final RestClient client;

    public GitHubClient(@Qualifier("github") RestClient client) {
        this.client = client;
    }

    public GitHubRepositoryResponse fetchRepository(String owner, String repo) {
        return client.get().uri("/repos/{owner}/{repo}", owner, repo).retrieve().body(GitHubRepositoryResponse.class);
    }
}
