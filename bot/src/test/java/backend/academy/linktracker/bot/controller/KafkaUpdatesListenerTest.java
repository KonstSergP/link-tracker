package backend.academy.linktracker.bot.controller;

import backend.academy.linktracker.bot.integration.IntegrationTestBase;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.context.TestPropertySource;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@TestPropertySource(properties = "app.scrapper.api-type=kafka")
public class KafkaUpdatesListenerTest extends IntegrationTestBase {

    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;

    @Value("${app.kafka.topic}")
    private String topicName;

    @Test
    void shouldSendInvalidMessageToDlq() {
        String dltTopic = topicName + ".DLT";

        Map<String, Object> props = KafkaTestUtils.consumerProps(kafka.getBootstrapServers(), "test-dlq-group", false);
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");

        Consumer<String, String> dltConsumer = new DefaultKafkaConsumerFactory<String, String>(props).createConsumer();
        dltConsumer.subscribe(List.of(dltTopic));

        String invalidJson = "abobus";
        kafkaTemplate.send(topicName, "1", invalidJson);

        ConsumerRecord<String, String> record =
                KafkaTestUtils.getSingleRecord(dltConsumer, dltTopic, Duration.ofSeconds(10));

        assertThat(record.value()).isEqualTo("abobus");
        dltConsumer.close();
    }
}
