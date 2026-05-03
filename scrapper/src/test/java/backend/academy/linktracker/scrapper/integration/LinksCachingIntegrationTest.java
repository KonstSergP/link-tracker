package backend.academy.linktracker.scrapper.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import backend.academy.linktracker.scrapper.model.Link;
import backend.academy.linktracker.scrapper.repository.ChatRepository;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import backend.academy.linktracker.scrapper.service.LinkService;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

public class LinksCachingIntegrationTest extends IntegrationTestBase {

    @Autowired
    private LinkService linkService;

    @MockitoBean
    private LinkRepository linkRepository;

    @MockitoBean
    private ChatRepository chatRepository;

    @Autowired
    private RedisConnectionFactory redisConnectionFactory;

    @Autowired
    private CacheManager cacheManager;

    @BeforeEach
    void setUp() {
        redisConnectionFactory.getConnection().serverCommands().flushDb();
        when(chatRepository.isChatRegistered(anyLong())).thenReturn(true);
    }

    @Test
    void getLinks_shouldCacheResult_andNotHitDatabaseTwice() {
        long chatId = 1000;
        List<Link> mockLinks = new ArrayList<>();
        mockLinks.add(new Link("https://github.com/user/repo", new ArrayList<>(List.of("java")), new ArrayList<>()));
        when(linkRepository.getLinksByChatId(eq(chatId), anyInt(), anyInt())).thenReturn(mockLinks);

        List<Link> result1 = linkService.getLinks(chatId, 10, 0);
        List<Link> result2 = linkService.getLinks(chatId, 10, 0);

        assertThat(result1).isEqualTo(mockLinks);
        assertThat(result2).isEqualTo(mockLinks);

        verify(linkRepository, times(1)).getLinksByChatId(eq(chatId), anyInt(), anyInt());
    }

    @Test
    void addLink_shouldEvictCache() throws InterruptedException {
        long chatId = 1001;
        List<Link> mockLinks = new ArrayList<>();
        mockLinks.add(new Link("https://old.com", new ArrayList<>(), new ArrayList<>()));
        when(linkRepository.getLinksByChatId(eq(chatId), anyInt(), anyInt())).thenReturn(mockLinks);
        when(linkRepository.existsByChatIdAndUrl(eq(chatId), eq("https://new.com")))
                .thenReturn(false);

        linkService.getLinks(chatId, 10, 0);
        Link newLink = new Link("https://new.com", new ArrayList<>(), new ArrayList<>());
        linkService.addLink(chatId, newLink);
        waitUntilCacheIsEvicted(chatId);
        linkService.getLinks(chatId, 10, 0);

        verify(linkRepository, times(2)).getLinksByChatId(eq(chatId), anyInt(), anyInt());
    }

    @Test
    void removeLink_shouldEvictCache() throws InterruptedException {
        long chatId = 1002;
        List<Link> mockLinks = new ArrayList<>();
        mockLinks.add(new Link("https://github.com", new ArrayList<>(), new ArrayList<>()));
        when(linkRepository.getLinksByChatId(eq(chatId), anyInt(), anyInt())).thenReturn(mockLinks);
        when(linkRepository.removeByChatIdAndUrl(eq(chatId), eq("https://github.com")))
                .thenReturn(Optional.of(mockLinks.getFirst()));

        linkService.getLinks(chatId, 10, 0);
        linkService.removeLink(chatId, "https://github.com");
        waitUntilCacheIsEvicted(chatId);
        linkService.getLinks(chatId, 10, 0);

        verify(linkRepository, times(2)).getLinksByChatId(eq(chatId), anyInt(), anyInt());
    }

    private void waitUntilCacheIsEvicted(long chatId) throws InterruptedException {
        Cache cache = cacheManager.getCache("links");
        if (cache != null) {
            long startTime = System.currentTimeMillis();
            while (cache.get(chatId) != null && (System.currentTimeMillis() - startTime) < 1000) {
                Thread.sleep(10);
            }
        }
    }
}
