package backend.academy.linktracker.scrapper.repository.jpa.interfaces;

import backend.academy.linktracker.scrapper.repository.jpa.entity.TagDbEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JpaTagInterface extends JpaRepository<TagDbEntity, Long> {
    Optional<TagDbEntity> findByName(String name);
}
