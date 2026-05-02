package backend.academy.linktracker.scrapper.scheduler;

import backend.academy.linktracker.scrapper.repository.OutboxRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.bot", name = "client-type", havingValue = "kafka")
public class OutboxWorker {

    private final OutboxRepository outboxRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;

    @Value("${app.kafka.topic}")
    private String topicName;

    @Scheduled(fixedDelay = 2000)
    public void processOutboxMessages() {
        var pendingMessages = outboxRepository.fetchPending(50);

        for (var msg : pendingMessages) {
            kafkaTemplate
                    .send(topicName, String.valueOf(msg.id()), msg.payload())
                    .whenComplete((result, ex) -> {
                        if (ex == null) {
                            outboxRepository.markAsProcessed(msg.id());
                            log.debug("Сообщение {} отправлено в Kafka", msg.id());
                        } else {
                            log.error("Ошибка отправки сообщения {} в Kafka", msg.id(), ex);
                        }
                    });
        }
    }
}
