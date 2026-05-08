package backend.academy.linktracker.scrapper.client.stackoverflow;

import backend.academy.linktracker.scrapper.dto.stackoverflow.StackOverflowResponse;
import backend.academy.linktracker.scrapper.dto.stackoverflow.StackOverflowResponse.QuestionInfo;
import backend.academy.linktracker.scrapper.dto.stackoverflow.StackOverflowResponse.UpdateItem;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class StackOverflowClient {

    private final RestClient client;

    public StackOverflowClient(@Qualifier("stackoverflow") RestClient client) {
        this.client = client;
    }

    @Retry(name = "stackoverflow-client")
    @CircuitBreaker(name = "stackoverflow-client")
    public StackOverflowResponse<QuestionInfo> fetchQuestion(long questionId) {
        return client.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/questions/{id}")
                        .queryParam("site", "stackoverflow")
                        .build(questionId))
                .retrieve()
                .body(new ParameterizedTypeReference<>() {});
    }

    @Retry(name = "stackoverflow-client")
    @CircuitBreaker(name = "stackoverflow-client")
    public StackOverflowResponse<UpdateItem> fetchAnswers(long questionId) {
        return client.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/questions/{id}/answers")
                        .queryParam("site", "stackoverflow")
                        .queryParam("order", "desc")
                        .queryParam("sort", "creation")
                        .queryParam("filter", "withbody")
                        .build(questionId))
                .retrieve()
                .body(new ParameterizedTypeReference<>() {});
    }

    @Retry(name = "stackoverflow-client")
    @CircuitBreaker(name = "stackoverflow-client")
    public StackOverflowResponse<UpdateItem> fetchComments(long questionId) {
        return client.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/questions/{id}/comments")
                        .queryParam("site", "stackoverflow")
                        .queryParam("order", "desc")
                        .queryParam("sort", "creation")
                        .queryParam("filter", "withbody")
                        .build(questionId))
                .retrieve()
                .body(new ParameterizedTypeReference<>() {});
    }
}
