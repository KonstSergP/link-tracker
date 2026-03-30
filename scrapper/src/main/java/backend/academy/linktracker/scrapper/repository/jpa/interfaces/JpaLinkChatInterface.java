package backend.academy.linktracker.scrapper.repository.jpa.interfaces;

import backend.academy.linktracker.scrapper.repository.jpa.entity.LinkChatDbEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface JpaLinkChatInterface extends JpaRepository<LinkChatDbEntity, Long> {
    boolean existsByChatIdAndLinkUrl(Long chatId, String url);

    Optional<LinkChatDbEntity> findByChatIdAndLinkUrl(Long chatId, String url);

    @EntityGraph(attributePaths = {"tags", "link"})
    Page<LinkChatDbEntity> findAllByChatId(Long chatId, Pageable pageable);

    boolean existsByLinkId(Long linkId);

    @Query("SELECT lc.chat.id FROM LinkChatDbEntity lc WHERE lc.link.id = :linkId")
    List<Long> findChatIdsByLinkId(@Param("linkId") Long linkId);
}
