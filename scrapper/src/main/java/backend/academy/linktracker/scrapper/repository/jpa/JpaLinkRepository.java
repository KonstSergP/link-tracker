package backend.academy.linktracker.scrapper.repository.jpa;

import static java.time.LocalDateTime.now;
import static java.time.temporal.ChronoUnit.MILLIS;

import backend.academy.linktracker.scrapper.model.Link;
import backend.academy.linktracker.scrapper.model.TrackedLink;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import backend.academy.linktracker.scrapper.repository.jpa.entity.ChatEntity;
import backend.academy.linktracker.scrapper.repository.jpa.entity.LinkChatEntity;
import backend.academy.linktracker.scrapper.repository.jpa.entity.LinkEntity;
import backend.academy.linktracker.scrapper.repository.jpa.entity.TagEntity;
import backend.academy.linktracker.scrapper.repository.jpa.interfaces.JpaChatInterface;
import backend.academy.linktracker.scrapper.repository.jpa.interfaces.JpaLinkChatInterface;
import backend.academy.linktracker.scrapper.repository.jpa.interfaces.JpaLinkInterface;
import backend.academy.linktracker.scrapper.repository.jpa.interfaces.JpaTagInterface;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@ConditionalOnProperty(prefix = "app.database", name = "access-type", havingValue = "orm")
@RequiredArgsConstructor
public class JpaLinkRepository implements LinkRepository {

    private final JpaChatInterface chatRepo;
    private final JpaLinkInterface linkRepo;
    private final JpaTagInterface tagRepo;
    private final JpaLinkChatInterface chatLinkRepo;

    @Override
    @Transactional
    public void addLinkToChat(Long chatId, Link link, LocalDateTime check, LocalDateTime update) {
        ChatEntity chat = chatRepo.getReferenceById(chatId);

        LinkEntity linkEntity = linkRepo.findByUrl(link.url()).orElseGet(() -> {
            LinkEntity newLink = new LinkEntity();
            newLink.setUrl(link.url());
            newLink.setCheckedAt(check);
            newLink.setUpdatedAt(update);
            return linkRepo.save(newLink);
        });

        LinkChatEntity chatLink = chatLinkRepo
                .findByChatIdAndLinkUrl(chatId, link.url())
                .orElseGet(() -> {
                    LinkChatEntity newChatLink = new LinkChatEntity();
                    newChatLink.setChat(chat);
                    newChatLink.setLink(linkEntity);
                    return newChatLink;
                });

        if (link.tags() != null) {
            for (String tagName : link.tags()) {
                TagEntity tag = tagRepo.findByName(tagName).orElseGet(() -> {
                    TagEntity newTag = new TagEntity();
                    newTag.setName(tagName);
                    return tagRepo.save(newTag);
                });
                if (!chatLink.getTags().contains(tag)) {
                    chatLink.getTags().add(tag);
                }
            }
        }
        chatLinkRepo.save(chatLink);
    }

    @Override
    public boolean existsByChatIdAndUrl(Long chatId, String url) {
        return chatLinkRepo.existsByChatIdAndLinkUrl(chatId, url);
    }

    @Override
    @Transactional
    public Optional<Link> removeByChatIdAndUrl(Long chatId, String url) {
        Optional<LinkChatEntity> chatLinkOpt = chatLinkRepo.findByChatIdAndLinkUrl(chatId, url);

        if (chatLinkOpt.isEmpty()) {
            return Optional.empty();
        }
        LinkChatEntity chatLink = chatLinkOpt.orElseThrow();
        LinkEntity linkEntity = chatLink.getLink();

        List<String> tags = chatLink.getTags().stream().map(TagEntity::getName).toList();
        Link domainLink = new Link(chatLink.getLink().getUrl(), tags, List.of());

        chatLinkRepo.delete(chatLink);
        chatLinkRepo.flush();
        if (!chatLinkRepo.existsByLinkId(linkEntity.getId())) {
            linkRepo.delete(linkEntity);
        }

        return Optional.of(domainLink);
    }

    @Override
    public List<Link> getLinksByChatId(Long chatId, int limit, int offset) {
        int page = offset / limit;
        PageRequest pageRequest = PageRequest.of(page, limit);

        return chatLinkRepo.findAllByChatId(chatId, pageRequest).stream()
                .map(chatLink -> {
                    List<String> tags =
                            chatLink.getTags().stream().map(TagEntity::getName).toList();
                    return new Link(chatLink.getLink().getUrl(), tags, List.of());
                })
                .toList();
    }

    @Override
    public List<TrackedLink> findAllOutdatedLinks(long intervalMillis, int limit) {
        return linkRepo
                .findAllByCheckedAtBeforeOrCheckedAtIsNull(now().minus(intervalMillis, MILLIS), Limit.of(limit))
                .stream()
                .map(entity ->
                        new TrackedLink(entity.getId(), entity.getUrl(), entity.getUpdatedAt(), entity.getCheckedAt()))
                .toList();
    }

    @Override
    public List<Long> findChatIdsByLinkId(Long linkId) {
        return chatLinkRepo.findChatIdsByLinkId(linkId);
    }

    @Override
    public void updateTimestamps(Long linkId, LocalDateTime lastCheck, LocalDateTime lastUpdate) {
        Optional<LinkEntity> linkEntity = linkRepo.findById(linkId);
        linkEntity.ifPresent(entity -> {
            entity.setCheckedAt(lastCheck);
            entity.setUpdatedAt(lastUpdate);
            linkRepo.save(entity);
        });
    }
}
