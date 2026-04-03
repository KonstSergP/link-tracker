package backend.academy.linktracker.scrapper.client.stackoverflow;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.web.client.RestClient;

import java.time.Instant;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;

class StackOverflowClientTest {

    @RegisterExtension
    static WireMockExtension wireMock = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    private StackOverflowClient stackOverflowClient;

    @BeforeEach
    void setUp() {
        int port = wireMock.getRuntimeInfo().getHttpPort();
        RestClient restClient =
                RestClient.builder().baseUrl("http://localhost:" + port).build();
        stackOverflowClient = new StackOverflowClient(restClient);
    }

    @Test
    void fetchQuestion_success() {
        long questionId = 12345L;
        var expectedDate = Instant.ofEpochSecond(1700000000);

        wireMock.stubFor(get(urlPathEqualTo("/questions/" + questionId))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                  "items": [
                                    {
                                      "title": "How to center a div?",
                                      "last_activity_date": 1700000000
                                    }
                                  ]
                                }
                            """)));

        var response = stackOverflowClient.fetchQuestion(questionId);

        assertThat(response).isNotNull();
        assertThat(response.items()).hasSize(1);
        assertThat(response.items().getFirst().lastActivityDate()).isEqualTo(expectedDate);
    }

    @Test
    void fetchAnswers_success() {
        long questionId = 12345L;

        wireMock.stubFor(get(urlPathEqualTo("/questions/" + questionId + "/answers"))
                .withQueryParam("filter", equalTo("withbody"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                  "items": [
                                    {
                                      "answer_id": 111,
                                      "creation_date": 1700000000,
                                      "body": "Use Rust",
                                      "owner": { "display_name": "Me" }
                                    }
                                  ]
                                }
                            """)));

        var response = stackOverflowClient.fetchAnswers(questionId);

        assertThat(response).isNotNull();
        assertThat(response.items()).hasSize(1);
        assertThat(response.items().getFirst().owner().displayName()).isEqualTo("Me");
        assertThat(response.items().getFirst().body()).contains("Rust");
    }
}
