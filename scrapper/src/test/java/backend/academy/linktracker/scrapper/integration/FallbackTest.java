package backend.academy.linktracker.scrapper.integration;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import backend.academy.linktracker.scrapper.client.bot.HttpBotClient;
import backend.academy.linktracker.scrapper.client.bot.KafkaBotClient;
import backend.academy.linktracker.scrapper.dto.link.LinkUpdateRequest;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
@ActiveProfiles("resilience")
@TestPropertySource(properties = "app.bot.client-type=http")
public class FallbackTest extends IntegrationTestBase {

    @Autowired
    private HttpBotClient httpBotClient;

    @MockitoBean
    private KafkaBotClient kafkaBotClient;

    @Test
    void shouldFallbackToKafkaWhenHttpFails() {
        LinkUpdateRequest update = new LinkUpdateRequest(1L, "http://url", "desc", null, List.of(1L));

        httpBotClient.sendUpdate(update);

        verify(kafkaBotClient, times(1)).sendUpdate(any(LinkUpdateRequest.class));
    }
}
