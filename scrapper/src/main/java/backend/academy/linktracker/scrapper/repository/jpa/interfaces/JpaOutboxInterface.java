package backend.academy.linktracker.scrapper.repository.jpa.interfaces;

import backend.academy.linktracker.scrapper.repository.jpa.entity.OutboxDbEntity;
import java.util.List;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JpaOutboxInterface extends JpaRepository<OutboxDbEntity, Long> {
    List<OutboxDbEntity> findByStatusOrderByCreatedAtAsc(String status, Limit limit);
}
