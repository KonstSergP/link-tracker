package backend.academy.linktracker.scrapper.repository.jpa.interfaces;

import backend.academy.linktracker.scrapper.repository.jpa.entity.OutboxDbEntity;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface JpaOutboxInterface extends JpaRepository<OutboxDbEntity, Long> {
    List<OutboxDbEntity> findByStatusOrderByCreatedAtAsc(String status, Limit limit);
}
