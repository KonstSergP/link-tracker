package backend.academy.linktracker.scrapper.dto.github;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;

public record GitHubEventResponse(
        String type,
        Actor actor,
        @JsonProperty("created_at") LocalDateTime createdAt,
        Payload payload) {
    public record Actor(String login) {}

    public record Payload(
            ItemInfo issue, @JsonProperty("pull_request") ItemInfo pullRequest, String action, Integer number) {}

    public record ItemInfo(String title, String body) {}
}
