package backend.academy.linktracker.ai.listener;

import backend.academy.linktracker.ProcessedUpdateEvent;
import backend.academy.linktracker.RawUpdateEvent;
import backend.academy.linktracker.ai.properties.KafkaProperties;
import backend.academy.linktracker.ai.service.FilterService;
import backend.academy.linktracker.ai.service.SummarizationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class KafkaUpdatesListener {

    private final FilterService filterService;
    private final SummarizationService summarizationService;
    private final KafkaProperties kafkaProperties;

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @KafkaListener(topics = "${ai-agent.kafka.topic-in}")
    public void listen(RawUpdateEvent update) {
        log.info("Получено сообщение из Kafka: ID={}", update.getId());

        if (!filterService.shouldProcess(update)) {
            log.info("Сообщение ID={} отфильтровано и не будет отправлено дальше.", update.getId());
            return;
        }

        String summarizedDescription =
                summarizationService.summarize(update.getDescription().toString());

        ProcessedUpdateEvent processedUpdate = ProcessedUpdateEvent.newBuilder()
                .setId(update.getId())
                .setUrl(update.getUrl())
                .setDescription(summarizedDescription)
                .setTgChatIds(update.getTgChatIds())
                .setPriority("HIGH")
                .build();

        kafkaTemplate
                .send(kafkaProperties.getTopicOut(), String.valueOf(processedUpdate.getId()), processedUpdate)
                .whenComplete((result, ex) -> {
                    if (ex == null) {
                        log.info(
                                "Сообщение ID={} успешно отправлено в топик {}",
                                processedUpdate.getId(),
                                kafkaProperties.getTopicOut());
                    } else {
                        log.error(
                                "Ошибка при отправке сообщения ID={} в топик {}",
                                processedUpdate.getId(),
                                kafkaProperties.getTopicOut(),
                                ex);
                    }
                });
    }
}
