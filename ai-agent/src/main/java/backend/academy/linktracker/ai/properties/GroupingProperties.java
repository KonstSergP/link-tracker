package backend.academy.linktracker.ai.properties;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "ai-agent.grouping")
public class GroupingProperties {
    private long windowMs = 30000;
}
