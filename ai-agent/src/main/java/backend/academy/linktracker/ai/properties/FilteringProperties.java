package backend.academy.linktracker.ai.properties;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import java.util.List;

@Getter
@Setter
@ConfigurationProperties(prefix = "ai-agent.filtering")
public class FilteringProperties {
    private List<String> stopWords = List.of();
    private List<String> excludedAuthors = List.of();
    private int minLength = 0;
}
