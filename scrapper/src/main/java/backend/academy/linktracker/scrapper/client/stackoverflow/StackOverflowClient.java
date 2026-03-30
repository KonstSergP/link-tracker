package backend.academy.linktracker.scrapper.client.stackoverflow;

import backend.academy.linktracker.scrapper.dto.stackoverflow.StackOverflowQuestionsResponse;
import backend.academy.linktracker.scrapper.dto.stackoverflow.StackOverflowQuestionsResponse.StackOverflowQuestionResponse;
import backend.academy.linktracker.scrapper.exception.StackOverflowQuestionException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class StackOverflowClient {

    private final RestClient client;

    public StackOverflowClient(@Qualifier("stackoverflow") RestClient client) {
        this.client = client;
    }

    public StackOverflowQuestionResponse fetchQuestion(long questionId) {
        try {
            var wrapper = client.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/questions/{id}")
                            .queryParam("site", "stackoverflow")
                            .build(questionId))
                    .retrieve()
                    .body(StackOverflowQuestionsResponse.class);

            if (wrapper != null && !wrapper.items().isEmpty()) {
                return wrapper.items().getFirst();
            }
        } catch (Exception e) {
            throw new StackOverflowQuestionException();
        }
        throw new StackOverflowQuestionException();
    }
}
