package backend.academy.linktracker.scrapper.client.bot;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import backend.academy.linktracker.scrapper.dto.link.LinkUpdateRequest;
import backend.academy.linktracker.scrapper.exception.InvalidRequestParametersException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.web.client.RestClient;

class HttpBotClientTest {

    @RegisterExtension
    static WireMockExtension wireMock = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    private HttpBotClient botClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        int port = wireMock.getRuntimeInfo().getHttpPort();
        RestClient restClient =
                RestClient.builder().baseUrl("http://localhost:" + port).build();
        botClient = new HttpBotClient(restClient, Optional.empty());
    }

    @Test
    void sendUpdate_success() throws Exception {
        LinkUpdateRequest update =
                new LinkUpdateRequest(123L, "https://example.com", "description", null, List.of(1L, 2L));
        String expectedBody = objectMapper.writeValueAsString(update);

        wireMock.stubFor(post(urlEqualTo("/updates"))
                .withRequestBody(equalToJson(expectedBody))
                .willReturn(aResponse().withStatus(200)));

        botClient.sendUpdate(update);

        wireMock.verify(postRequestedFor(urlEqualTo("/updates")).withRequestBody(equalToJson(expectedBody)));
    }

    @Test
    void sendUpdate_whenErrorStatus_throws() {
        LinkUpdateRequest update = new LinkUpdateRequest(123L, "https://example.com", "description", null, List.of(1L));

        wireMock.stubFor(post(urlEqualTo("/updates")).willReturn(aResponse().withStatus(400)));

        assertThatThrownBy(() -> botClient.sendUpdate(update)).isInstanceOf(InvalidRequestParametersException.class);

        wireMock.verify(postRequestedFor(urlEqualTo("/updates")));
    }

    @Test
    void sendUpdate_whenServerError_throws() {
        LinkUpdateRequest update = new LinkUpdateRequest(123L, "https://example.com", "description", null, List.of(1L));

        wireMock.stubFor(post(urlEqualTo("/updates")).willReturn(aResponse().withStatus(500)));

        assertThatThrownBy(() -> botClient.sendUpdate(update)).isInstanceOf(InvalidRequestParametersException.class);

        wireMock.verify(postRequestedFor(urlEqualTo("/updates")));
    }
}
