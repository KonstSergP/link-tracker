package backend.academy.linktracker.scrapper.client.bot;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.scrapper.dto.link.LinkUpdateRequest;
import backend.academy.linktracker.scrapper.integration.IntegrationTestBase;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(
        properties = {"app.bot.client-type=kafka", "spring.kafka.properties.schema.registry.url=mock://localhost:8085"})
public class KafkaBotClientTest extends IntegrationTestBase {

    @Autowired
    private KafkaBotClient kafkaBotClient;

    @Value("${app.kafka.topic}")
    private String topicName;

    private Consumer<String, String> consumer;

    @BeforeEach
    void setUp() {
        Map<String, Object> props = KafkaTestUtils.consumerProps(kafka.getBootstrapServers(), "test-group", false);
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        DefaultKafkaConsumerFactory<String, String> cf = new DefaultKafkaConsumerFactory<>(props);
        consumer = cf.createConsumer();
        consumer.subscribe(List.of(topicName));
        consumer.poll(Duration.ofMillis(100));
    }

    @AfterEach
    void tearDown() {
        consumer.close();
    }

    @Test
    void shouldSendMessageToKafkaTopic() {
        LinkUpdateRequest update = new LinkUpdateRequest(1L, "https://github.com", "Новый коммит", null, List.of(123L));

        kafkaBotClient.sendUpdate(update);

        ConsumerRecord<String, String> record =
                KafkaTestUtils.getSingleRecord(consumer, topicName, Duration.ofSeconds(5));

        assertThat(record.key()).isEqualTo("1");
        assertThat(record.value()).contains("Новый коммит");
    }
}
