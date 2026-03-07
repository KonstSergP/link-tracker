package backend.academy.linktracker.scrapper.model;

import static java.time.OffsetDateTime.now;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class TrackedLink {
    private Long id;
    private String url;
    private OffsetDateTime lastUpdate;
    private OffsetDateTime lastCheck;

    private final Map<Long, LinkSubscription> subscriptions = new HashMap<>();

    public TrackedLink(Long id, String url) {
        this.id = id;
        this.url = url;
        this.lastUpdate = now();
        this.lastCheck = now();
    }

    public List<Long> getChatIds() {
        return subscriptions.keySet().stream().toList();
    }
}
