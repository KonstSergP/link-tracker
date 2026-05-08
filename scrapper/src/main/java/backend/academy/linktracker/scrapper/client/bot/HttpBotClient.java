package backend.academy.linktracker.scrapper.client.bot;

import backend.academy.linktracker.scrapper.dto.link.LinkUpdateRequest;
import backend.academy.linktracker.scrapper.exception.InvalidRequestParametersException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
@ConditionalOnProperty(prefix = "app.bot", name = "client-type", havingValue = "http", matchIfMissing = true)
public class HttpBotClient implements BotClient {

    private final RestClient restClient;

    public HttpBotClient(@Qualifier("bot") RestClient restClient) {
        this.restClient = restClient;
    }

    @Retry(name = "bot-client")
    @CircuitBreaker(name = "bot-client")
    public void sendUpdate(LinkUpdateRequest update) {
        restClient
                .post()
                .uri("/updates")
                .body(update)
                .retrieve()
                .onStatus(HttpStatusCode::isError, HttpBotClient::handleError)
                .toBodilessEntity();
    }

    @SuppressWarnings("PMD.UnusedFormalParameter")
    private static void handleError(HttpRequest request, ClientHttpResponse response) {
        throw new InvalidRequestParametersException();
    }
}
