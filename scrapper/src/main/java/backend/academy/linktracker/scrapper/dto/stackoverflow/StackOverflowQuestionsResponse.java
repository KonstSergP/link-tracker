package backend.academy.linktracker.scrapper.dto.stackoverflow;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;
import java.util.List;

public record StackOverflowQuestionsResponse(List<StackOverflowQuestionResponse> items) {
    public record StackOverflowQuestionResponse(
            @JsonProperty("last_activity_date") LocalDateTime lastActivityDate) {}
}
