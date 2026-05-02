package backend.academy.linktracker.scrapper.repository;

import backend.academy.linktracker.scrapper.model.OutboxMessage;
import java.util.List;

public interface OutboxRepository {
    void save(String payload);

    List<OutboxMessage> fetchPending(int batchSize);

    void markAsProcessed(Long id);
}
