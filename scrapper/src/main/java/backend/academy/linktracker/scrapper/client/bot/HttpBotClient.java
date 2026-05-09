package backend.academy.linktracker.scrapper.client.bot;

import backend.academy.linktracker.scrapper.dto.link.LinkUpdateRequest;
import backend.academy.linktracker.scrapper.exception.InvalidRequestParametersException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Optional;

@Slf4j
@Primary
@Component
@ConditionalOnProperty(prefix = "app.bot", name = "client-type", havingValue = "http", matchIfMissing = true)
public class HttpBotClient implements BotClient {

    private final RestClient restClient;
    private final Optional<KafkaBotClient> kafkaBotClient;

    public HttpBotClient(@Qualifier("bot") RestClient restClient, Optional<KafkaBotClient> kafkaBotClient) {
        this.restClient = restClient;
        this.kafkaBotClient = kafkaBotClient;
    }

    @Retry(name = "bot-client", fallbackMethod = "sendUpdateFallback")
    @CircuitBreaker(name = "bot-client", fallbackMethod = "sendUpdateFallback")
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

    public void sendUpdateFallback(LinkUpdateRequest update, Exception ex) {
        log.warn("HTTP недоступен: {}", ex.getMessage());

        kafkaBotClient.ifPresentOrElse(
                kafkaClient -> {
                    log.info("Отправка с помощью Kafka");
                    kafkaClient.sendUpdate(update);
                },
                () -> {
                    log.error("Альтернативный транспорт не настроен. Сообщение ID={} утеряно.", update.id());
                    throw new RuntimeException("Каналы связи недоступны.", ex);
                });
    }
}
