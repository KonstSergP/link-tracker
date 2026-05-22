package backend.academy.linktracker.ai.listener;

import backend.academy.linktracker.RawUpdateEvent;
import backend.academy.linktracker.ai.model.Priority;
import backend.academy.linktracker.ai.service.FilterService;
import backend.academy.linktracker.ai.service.GroupingService;
import backend.academy.linktracker.ai.service.PrioritizationService;
import backend.academy.linktracker.ai.service.SummarizationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class KafkaUpdatesListener {

    private final FilterService filterService;
    private final SummarizationService summarizationService;
    private final PrioritizationService prioritizationService;
    private final GroupingService groupingService;

    @KafkaListener(topics = "${ai-agent.kafka.topic-in}")
    public void listen(RawUpdateEvent update) {
        log.info("Получено сообщение из Kafka: ID={}", update.getId());

        if (!filterService.shouldProcess(update)) {
            log.info("Сообщение ID={} отфильтровано и не будет отправлено дальше.", update.getId());
            return;
        }

        String rawDescription = update.getDescription().toString();
        Priority priority = prioritizationService.determinePriority(rawDescription);
        String summarizedDescription = summarizationService.summarize(rawDescription);

        groupingService.addUpdate(
                update.getId(), update.getUrl().toString(), summarizedDescription, priority, update.getTgChatIds());
    }
}
