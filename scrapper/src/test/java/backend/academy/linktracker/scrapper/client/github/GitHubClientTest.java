package backend.academy.linktracker.scrapper.client.github;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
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
    void fetchEvents_success() {
        String owner = "konstsergp";
        String repo = "Hello-World";

        wireMock.stubFor(get(urlEqualTo("/repos/" + owner + "/" + repo + "/events"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                [
                                  {
                                    "type": "IssuesEvent",
                                    "actor": { "login": "konstsergp" },
                                    "created_at": "2023-10-01T12:34:56Z",
                                    "payload": { "issue": { "title": "Test" } }
                                  }
                                ]
                            """)));

        var response = gitHubClient.fetchEvents(owner, repo);

        assertThat(response).isNotNull();
        assertThat(response).hasSize(1);
        assertThat(response.getFirst().type()).isEqualTo("IssuesEvent");
        assertThat(response.getFirst().actor().login()).isEqualTo("konstsergp");
    }

    @Test
    void fetchEvents_notFound() {
        wireMock.stubFor(
                get(urlMatching("/repos/.*/events")).willReturn(aResponse().withStatus(404)));
        assertThatThrownBy(() -> gitHubClient.fetchEvents("unknown", "unknown"));
    }
}
