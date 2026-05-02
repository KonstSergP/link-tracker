package backend.academy.linktracker.scrapper.client.bot;

import backend.academy.linktracker.scrapper.dto.link.LinkUpdateRequest;
import backend.academy.linktracker.scrapper.repository.OutboxRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@Component
@ConditionalOnProperty(prefix = "app.bot", name = "client-type", havingValue = "kafka")
@RequiredArgsConstructor
public class KafkaBotClient implements BotClient {

    private final OutboxRepository outboxRepository;
    private final ObjectMapper objectMapper;

    @Override
    public void sendUpdate(LinkUpdateRequest update) {
        String payload = objectMapper.writeValueAsString(update);
        outboxRepository.save(payload);
    }
}
