package backend.academy.linktracker.scrapper.repository.jpa.interfaces;

import backend.academy.linktracker.scrapper.repository.jpa.entity.TagEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JpaTagInterface extends JpaRepository<TagEntity, Long> {
    Optional<TagEntity> findByName(String name);
}
