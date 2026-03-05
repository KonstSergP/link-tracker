package backend.academy.linktracker.scrapper.client;

import backend.academy.linktracker.scrapper.dto.StackOverflowQuestionsResponse;
import backend.academy.linktracker.scrapper.dto.StackOverflowQuestionsResponse.StackOverflowQuestionResponse;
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
        var wrapper = client.get()
                .uri("/questions/{id}?site=stackoverflow", questionId)
                .retrieve()
                .body(StackOverflowQuestionsResponse.class);

        if (wrapper != null && wrapper.items() != null && !wrapper.items().isEmpty()) {
            return wrapper.items().getFirst();
        }
        throw new StackOverflowQuestionException();
    }
}
