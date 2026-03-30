package backend.academy.linktracker.scrapper.client.stackoverflow;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static java.time.LocalDateTime.now;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import backend.academy.linktracker.scrapper.dto.stackoverflow.StackOverflowQuestionsResponse;
import backend.academy.linktracker.scrapper.dto.stackoverflow.StackOverflowQuestionsResponse.StackOverflowQuestionResponse;
import backend.academy.linktracker.scrapper.exception.StackOverflowQuestionException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.web.client.RestClient;

class StackOverflowClientTest {

    @RegisterExtension
    static WireMockExtension wireMock = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    private StackOverflowClient stackOverflowClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        objectMapper.registerModule(new JavaTimeModule());
        int port = wireMock.getRuntimeInfo().getHttpPort();
        RestClient restClient =
                RestClient.builder().baseUrl("http://localhost:" + port).build();
        stackOverflowClient = new StackOverflowClient(restClient);
    }

    @Test
    void fetchQuestion_success() throws Exception {
        long questionId = 12345L;
        LocalDateTime now = now();
        StackOverflowQuestionResponse expectedQuestion = new StackOverflowQuestionResponse(now);
        StackOverflowQuestionsResponse wrapper = new StackOverflowQuestionsResponse(List.of(expectedQuestion));

        wireMock.stubFor(get(urlPathEqualTo("/questions/" + questionId))
                .withQueryParam("site", equalTo("stackoverflow"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(objectMapper.writeValueAsString(wrapper))));

        StackOverflowQuestionResponse actual = stackOverflowClient.fetchQuestion(questionId);

        assertThat(actual).isNotNull();
        assertThat(actual.lastActivityDate()).isEqualTo(now);
    }

    @Test
    void fetchQuestion_emptyItems_throwsException() throws Exception {
        long questionId = 12345L;
        StackOverflowQuestionsResponse emptyWrapper = new StackOverflowQuestionsResponse(List.of());

        wireMock.stubFor(get(urlPathEqualTo("/questions/" + questionId))
                .withQueryParam("site", equalTo("stackoverflow"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(objectMapper.writeValueAsString(emptyWrapper))));

        assertThatThrownBy(() -> stackOverflowClient.fetchQuestion(questionId))
                .isInstanceOf(StackOverflowQuestionException.class);
    }

    @Test
    void fetchQuestion_nullBody_throwsException() {
        long questionId = 12345L;

        wireMock.stubFor(get(urlPathEqualTo("/questions/" + questionId))
                .withQueryParam("site", equalTo("stackoverflow"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("null"))); // тело "null" превратится в null при десериализации

        assertThatThrownBy(() -> stackOverflowClient.fetchQuestion(questionId))
                .isInstanceOf(StackOverflowQuestionException.class);
    }

    @Test
    void fetchQuestion_notFound() {
        long questionId = 999L;

        wireMock.stubFor(get(urlPathEqualTo("/questions/" + questionId))
                .withQueryParam("site", equalTo("stackoverflow"))
                .willReturn(aResponse().withStatus(404)));

        assertThatThrownBy(() -> stackOverflowClient.fetchQuestion(questionId));
    }

    @Test
    void fetchQuestion_serverError() {
        long questionId = 12345L;

        wireMock.stubFor(get(urlPathEqualTo("/questions/" + questionId))
                .withQueryParam("site", equalTo("stackoverflow"))
                .willReturn(aResponse().withStatus(500)));

        assertThatThrownBy(() -> stackOverflowClient.fetchQuestion(questionId));
    }

    @Test
    void fetchQuestion_invalidJson() {
        long questionId = 12345L;

        wireMock.stubFor(get(urlPathEqualTo("/questions/" + questionId))
                .withQueryParam("site", equalTo("stackoverflow"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{invalid json}")));

        assertThatThrownBy(() -> stackOverflowClient.fetchQuestion(questionId));
    }
}
