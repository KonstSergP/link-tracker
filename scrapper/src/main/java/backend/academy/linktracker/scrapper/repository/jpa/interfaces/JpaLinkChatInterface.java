package backend.academy.linktracker.scrapper.repository.jpa.interfaces;

import backend.academy.linktracker.scrapper.repository.jpa.entity.LinkChatEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface JpaLinkChatInterface extends JpaRepository<LinkChatEntity, Long> {
    boolean existsByChatIdAndLinkUrl(Long chatId, String url);

    Optional<LinkChatEntity> findByChatIdAndLinkUrl(Long chatId, String url);

    @EntityGraph(attributePaths = {"tags", "link"})
    Page<LinkChatEntity> findAllByChatId(Long chatId, Pageable pageable);

    boolean existsByLinkId(Long linkId);

    @Query("SELECT lc.chat.id FROM LinkChatEntity lc WHERE lc.link.id = :linkId")
    List<Long> findChatIdsByLinkId(@Param("linkId") Long linkId);
}
