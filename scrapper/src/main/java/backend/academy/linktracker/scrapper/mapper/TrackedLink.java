package backend.academy.linktracker.scrapper.mapper;


import lombok.Getter;
import lombok.Setter;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;

@Getter
@Setter
public class TrackedLink {
    private String url;
    private OffsetDateTime lastUpdate = OffsetDateTime.MIN;
    private OffsetDateTime lastCheck = OffsetDateTime.MIN;

    private final Map<Long, LinkSubscription> subscriptions = new HashMap<>();

    public TrackedLink(String url) {
        this.url = url;
    }
}
