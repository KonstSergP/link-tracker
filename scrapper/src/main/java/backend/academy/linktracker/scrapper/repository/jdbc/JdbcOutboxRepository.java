package backend.academy.linktracker.scrapper.repository.jdbc;

import backend.academy.linktracker.scrapper.model.OutboxMessage;
import backend.academy.linktracker.scrapper.repository.OutboxRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.database", name = "access-type", havingValue = "jdbc", matchIfMissing = true)
public class JdbcOutboxRepository implements OutboxRepository {

    private final JdbcClient jdbcClient;

    @Override
    public void save(String payload) {
        jdbcClient
                .sql("INSERT INTO outbox_messages (payload, status) VALUES (?, 'PENDING')")
                .param(payload)
                .update();
    }

    @Override
    public List<OutboxMessage> fetchPending(int batchSize) {
        return jdbcClient
                .sql("SELECT id, payload FROM outbox_messages WHERE status = 'PENDING' ORDER BY created_at ASC LIMIT ?")
                .param(batchSize)
                .query(OutboxMessage.class)
                .list();
    }

    @Override
    public void markAsProcessed(Long id) {
        jdbcClient
                .sql("UPDATE outbox_messages SET status = 'PROCESSED' WHERE id = ?")
                .param(id)
                .update();
    }
}
