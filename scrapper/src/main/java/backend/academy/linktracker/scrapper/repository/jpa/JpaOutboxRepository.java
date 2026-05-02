package backend.academy.linktracker.scrapper.repository.jpa;

import backend.academy.linktracker.scrapper.model.OutboxMessage;
import backend.academy.linktracker.scrapper.repository.OutboxRepository;
import backend.academy.linktracker.scrapper.repository.jpa.entity.OutboxDbEntity;
import backend.academy.linktracker.scrapper.repository.jpa.interfaces.JpaOutboxInterface;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@ConditionalOnProperty(prefix = "app.database", name = "access-type", havingValue = "orm")
@RequiredArgsConstructor
public class JpaOutboxRepository implements OutboxRepository {

    private final JpaOutboxInterface jpaInterface;

    @Override
    public void save(String payload) {
        OutboxDbEntity entity = new OutboxDbEntity();
        entity.setPayload(payload);
        jpaInterface.save(entity);
    }

    @Override
    public List<OutboxMessage> fetchPending(int batchSize) {
        return jpaInterface.findByStatusOrderByCreatedAtAsc("PENDING", Limit.of(batchSize))
                           .stream()
                           .map(e -> new OutboxMessage(e.getId(), e.getPayload()))
                           .toList();
    }

    @Override
    public void markAsProcessed(Long id) {
        jpaInterface.findById(id).ifPresent(entity -> {
            entity.setStatus("PROCESSED");
            jpaInterface.save(entity);
        });
    }
}
