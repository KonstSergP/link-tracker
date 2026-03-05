package backend.academy.linktracker.scrapper.client;

import backend.academy.linktracker.scrapper.dto.LinkUpdate;
import backend.academy.linktracker.scrapper.exception.InvalidRequestParametersException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class BotClient {

    private final RestClient restClient;

    public BotClient(@Qualifier("bot") RestClient restClient) {
        this.restClient = restClient;
    }

    public void sendUpdate(LinkUpdate update) {
        restClient
                .post()
                .uri("/updates")
                .body(update)
                .retrieve()
                .onStatus(HttpStatusCode::isError, BotClient::handleError)
                .toBodilessEntity();
    }

    private static void handleError(HttpRequest request, ClientHttpResponse response) {
        throw new InvalidRequestParametersException();
    }
}
