package backend.academy.linktracker.ai.properties;

import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "ai-agent.prioritization")
public class PrioritizationProperties {
    private List<String> highKeywords = List.of();
    private List<String> lowKeywords = List.of();
}
