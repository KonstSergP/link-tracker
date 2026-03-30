package backend.academy.linktracker.scrapper.dto.github;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;

public record GitHubRepositoryResponse(
        @JsonProperty("updated_at") LocalDateTime updatedAt) {}
