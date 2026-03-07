package backend.academy.linktracker.scrapper;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import backend.academy.linktracker.scrapper.client.GitHubClient;
import backend.academy.linktracker.scrapper.dto.GitHubRepositoryResponse;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.web.client.RestClient;

class GitHubClientTest {

    @RegisterExtension
    static WireMockExtension wireMock = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    private GitHubClient gitHubClient;

    @BeforeEach
    void setUp() {
        int port = wireMock.getRuntimeInfo().getHttpPort();
        RestClient restClient =
                RestClient.builder().baseUrl("http://localhost:" + port).build();
        gitHubClient = new GitHubClient(restClient);
    }

    @Test
    void fetchRepository_success() {
        String owner = "octocat";
        String repo = "Hello-World";
        String updatedAt = "2023-10-01T12:34:56Z";

        wireMock.stubFor(get(urlEqualTo("/repos/" + owner + "/" + repo))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"updated_at\": \"" + updatedAt + "\"}")));

        GitHubRepositoryResponse response = gitHubClient.fetchRepository(owner, repo);

        assertThat(response).isNotNull();
        assertThat(response.updatedAt()).isEqualTo(OffsetDateTime.parse(updatedAt));
    }

    @Test
    void fetchRepository_notFound() {
        String owner = "unknown";
        String repo = "unknown";

        wireMock.stubFor(get(urlEqualTo("/repos/" + owner + "/" + repo))
                .willReturn(aResponse().withStatus(404)));

        assertThatThrownBy(() -> gitHubClient.fetchRepository(owner, repo));
    }

    @Test
    void fetchRepository_invalidJson() {
        String owner = "octocat";
        String repo = "Hello-World";

        wireMock.stubFor(get(urlEqualTo("/repos/" + owner + "/" + repo))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{invalid json}")));

        assertThatThrownBy(() -> gitHubClient.fetchRepository(owner, repo));
    }

    @Test
    void fetchRepository_serverError() {
        String owner = "octocat";
        String repo = "Hello-World";

        wireMock.stubFor(get(urlEqualTo("/repos/" + owner + "/" + repo))
                .willReturn(aResponse().withStatus(500)));

        assertThatThrownBy(() -> gitHubClient.fetchRepository(owner, repo));
    }
}
