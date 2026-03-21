package backend.academy.linktracker.scrapper.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Getter
@Setter
@AllArgsConstructor
public class TrackedLink {
    private Long id;
    private String url;
    private LocalDateTime lastUpdate;
    private LocalDateTime lastCheck;

    private final Map<Long, LinkSubscription> subscriptions = new HashMap<>();

    public List<Long> getChatIds() {
        return subscriptions.keySet().stream().toList();
    }
}
