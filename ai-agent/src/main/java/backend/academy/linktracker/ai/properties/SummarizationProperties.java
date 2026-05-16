package backend.academy.linktracker.ai.properties;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@Getter
@Setter
@ConfigurationProperties(prefix = "ai-agent.summarization")
public class SummarizationProperties {
    private int threshold = 500;

    private String apiUrl = "https://api-inference.huggingface.co/models/facebook/bart-large-cnn";
    private String apiToken;

    @NotNull
    private SummarizationType type = SummarizationType.STUB;

    public enum SummarizationType {
        STUB,
        AI
    }
}
