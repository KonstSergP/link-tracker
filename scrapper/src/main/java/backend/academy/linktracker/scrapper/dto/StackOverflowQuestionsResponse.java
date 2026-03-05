package backend.academy.linktracker.scrapper.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.OffsetDateTime;
import java.util.List;

public record StackOverflowQuestionsResponse(List<StackOverflowQuestionResponse> items) {
    public record StackOverflowQuestionResponse(
            @JsonProperty("last_activity_date") OffsetDateTime lastActivityDate) {}
}
