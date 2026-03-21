package backend.academy.linktracker.scrapper.repository.jpa.interfaces;

import backend.academy.linktracker.scrapper.repository.jpa.entity.LinkChatEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface JpaLinkChatInterface extends JpaRepository<LinkChatEntity, Long> {
    boolean existsByChatIdAndLinkUrl(Long chatId, String url);

    Optional<LinkChatEntity> findByChatIdAndLinkUrl(Long chatId, String url);

    @EntityGraph(attributePaths = {"tags", "link"})
    Page<LinkChatEntity> findAllByChatId(Long chatId, Pageable pageable);
}
