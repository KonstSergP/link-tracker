package backend.academy.linktracker.scrapper.repository.jpa.interfaces;

import backend.academy.linktracker.scrapper.repository.jpa.entity.LinkDbEntity;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JpaLinkInterface extends JpaRepository<LinkDbEntity, Long> {
    Optional<LinkDbEntity> findByUrl(String url);

    List<LinkDbEntity> findAllByCheckedAtBeforeOrCheckedAtIsNull(LocalDateTime checkedAtBefore, Limit limit);
}
