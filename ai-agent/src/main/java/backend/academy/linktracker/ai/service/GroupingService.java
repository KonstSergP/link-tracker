package backend.academy.linktracker.ai.service;

import backend.academy.linktracker.ProcessedUpdateEvent;
import backend.academy.linktracker.ai.model.Priority;
import backend.academy.linktracker.ai.properties.KafkaProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static backend.academy.linktracker.ai.model.Priority.LOW;

@Slf4j
@Service
@RequiredArgsConstructor
public class GroupingService {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final KafkaProperties kafkaProperties;

    private Map<Long, List<UpdateItem>> buffer = new ConcurrentHashMap<>();

    public record UpdateItem(Long id, String url, String description, Priority priority) {}

    public synchronized void addUpdate(
            Long id, String url, String description, Priority priority, List<Long> tgChatIds) {
        UpdateItem item = new UpdateItem(id, url, description, priority);
        for (Long chatId : tgChatIds) {
            buffer.computeIfAbsent(chatId, k -> new ArrayList<>()).add(item);
        }
    }

    @Scheduled(fixedDelayString = "${ai-agent.grouping.window-ms}")
    public void flush() {
        Map<Long, List<UpdateItem>> currentBuffer;

        synchronized (this) {
            if (buffer.isEmpty()) return;
            currentBuffer = buffer;
            buffer = new ConcurrentHashMap<>();
        }

        for (Map.Entry<Long, List<UpdateItem>> entry : currentBuffer.entrySet()) {
            Long chatId = entry.getKey();
            List<UpdateItem> items = entry.getValue();

            if (items.size() == 1) {
                UpdateItem single = items.getFirst();
                sendToKafka(chatId, single.id(), single.url(), single.description(), single.priority());
            } else {
                StringBuilder groupedDescription = new StringBuilder();
                int maxPriorityValue = 0;
                Priority maxPriority = LOW;

                Long firstId = items.getFirst().id();
                String firstUrl = items.getFirst().url();

                for (int i = 0; i < items.size(); i++) {
                    UpdateItem item = items.get(i);
                    groupedDescription
                            .append(i + 1)
                            .append(". ")
                            .append(item.description())
                            .append("\n");

                    int pVal = getPriorityValue(item.priority());
                    if (pVal > maxPriorityValue) {
                        maxPriorityValue = pVal;
                        maxPriority = item.priority();
                    }
                }
                sendToKafka(
                        chatId, firstId, firstUrl, groupedDescription.toString().trim(), maxPriority);
            }
        }
    }

    private void sendToKafka(Long chatId, Long id, String url, String description, Priority priority) {
        ProcessedUpdateEvent event = ProcessedUpdateEvent.newBuilder()
                .setId(id)
                .setUrl(url)
                .setDescription(description)
                .setTgChatIds(List.of(chatId))
                .setPriority(priority.toString())
                .build();

        kafkaTemplate
                .send(kafkaProperties.getTopicOut(), String.valueOf(id), event)
                .whenComplete((result, ex) -> {
                    if (ex == null) {
                        log.info(
                                "Сообщение для чата {} отправлено в топик {} с приоритетом {}",
                                chatId,
                                kafkaProperties.getTopicOut(),
                                priority);
                    } else {
                        log.error("Ошибка при отправке сообщения для чата {}", chatId, ex);
                    }
                });
    }

    private int getPriorityValue(Priority priority) {
        return switch (priority) {
            case HIGH -> 3;
            case MEDIUM -> 2;
            default -> 1;
        };
    }
}
