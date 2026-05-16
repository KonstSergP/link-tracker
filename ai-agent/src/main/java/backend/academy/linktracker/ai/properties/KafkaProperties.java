package backend.academy.linktracker.ai.properties;

import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@Getter
@Setter
@ConfigurationProperties(prefix = "ai-agent.kafka")
public class KafkaProperties {
    @NotEmpty
    private String topicIn;

    @NotEmpty
    private String topicOut;
}
