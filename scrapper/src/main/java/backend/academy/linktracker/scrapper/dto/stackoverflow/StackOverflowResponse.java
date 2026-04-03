package backend.academy.linktracker.scrapper.dto.stackoverflow;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.List;

public record StackOverflowResponse<T>(List<T> items) {

    public record QuestionInfo(
            String title,
            @JsonProperty("last_activity_date") Instant lastActivityDate) {}

    public record UpdateItem(
            Owner owner,
            @JsonProperty("creation_date") Instant creationDate,
            String body,
            @JsonProperty("answer_id") Long answerId) {

        public String getType() {
            return answerId != null ? "Ответ" : "Комментарий";
        }
    }

    public record Owner(@JsonProperty("display_name") String displayName) {}
}
