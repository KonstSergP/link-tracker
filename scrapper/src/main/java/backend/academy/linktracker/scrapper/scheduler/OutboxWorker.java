package backend.academy.linktracker.scrapper.scheduler;

import backend.academy.linktracker.LinkUpdateEvent;
import backend.academy.linktracker.scrapper.dto.link.LinkUpdateRequest;
import backend.academy.linktracker.scrapper.repository.OutboxRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.bot", name = "client-type", havingValue = "kafka")
public class OutboxWorker {

    private final OutboxRepository outboxRepository;
    private final KafkaTemplate<String, LinkUpdateEvent> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @Value("${app.kafka.topic}")
    private String topicName;

    @Scheduled(fixedDelay = 2000)
    public void processOutboxMessages() {
        var pendingMessages = outboxRepository.fetchPending(50);

        for (var msg : pendingMessages) {
            try {
                LinkUpdateRequest req = objectMapper.readValue(msg.payload(), LinkUpdateRequest.class);

                LinkUpdateEvent event = LinkUpdateEvent.newBuilder()
                        .setId(req.id())
                        .setUrl(req.url())
                        .setDescription(req.description())
                        .setTgChatIds(req.tgChatIds())
                        .build();

                kafkaTemplate
                        .send(topicName, String.valueOf(event.getId()), event)
                        .whenComplete((result, ex) -> {
                            if (ex == null) {
                                outboxRepository.markAsProcessed(msg.id());
                            } else {
                                log.error("Ошибка отправки", ex);
                            }
                        });
            } catch (Exception e) {
                log.error("Ошибка парсинга Outbox сообщения", e);
            }
        }
    }
}
