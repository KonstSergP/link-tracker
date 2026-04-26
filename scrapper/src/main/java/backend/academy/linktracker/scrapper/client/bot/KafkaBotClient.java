package backend.academy.linktracker.scrapper.client.bot;

import backend.academy.linktracker.scrapper.dto.link.LinkUpdateRequest;
import backend.academy.linktracker.scrapper.properties.KafkaProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import static java.lang.String.valueOf;

@Slf4j
@Component
@ConditionalOnProperty(prefix = "app.bot", name = "client-type", havingValue = "kafka")
@RequiredArgsConstructor
public class KafkaBotClient implements BotClient {

    private final KafkaTemplate<String, LinkUpdateRequest> kafkaTemplate;
    private final KafkaProperties props;

    @Override
    public void sendUpdate(LinkUpdateRequest update) {
        log.debug("Отправка обновления в Kafka топик {}: {}", props.getTopic(), update);

        String key = valueOf(update.id());

        kafkaTemplate.send(props.getTopic(), key, update).whenComplete((result, ex) -> {
            if (ex == null) {
                log.info(
                        "Успешно отправлено уведомление для ссылки ID={}, партиция={}",
                        update.id(),
                        result.getRecordMetadata().partition());
            } else {
                log.error("Ошибка при отправке сообщения в Kafka для ссылки ID={}", update.id(), ex);
            }
        });
    }
}
