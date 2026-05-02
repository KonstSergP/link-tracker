package backend.academy.linktracker.bot.controller;

import backend.academy.linktracker.bot.integration.IntegrationTestBase;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.ByteArrayDeserializer;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.context.TestPropertySource;
import org.springframework.util.backoff.FixedBackOff;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@TestPropertySource(properties = "app.scrapper.api-type=kafka")
public class KafkaUpdatesListenerTest extends IntegrationTestBase {

    @Value("${app.kafka.topic}")
    private String topicName;

    @TestConfiguration
    static class TopicConfig {
        @Bean("link-updates")
        public NewTopic linkUpdatesTopic(@Value("${app.kafka.topic}") String topicName) {
            return TopicBuilder.name(topicName).partitions(1).replicas(1).build();
        }

        @Bean("link-updates-DLT")
        public NewTopic linkUpdatesTopicDLT(@Value("${app.kafka.topic}") String topicName) {
            return TopicBuilder.name(topicName + "-dlt")
                    .partitions(1)
                    .replicas(1)
                    .build();
        }
    }

    @Test
    void shouldSendInvalidMessageToDlq() {
        String dltTopic = topicName + "-dlt";

        Map<String, Object> producerProps = KafkaTestUtils.producerProps(kafka.getBootstrapServers());
        producerProps.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        producerProps.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, ByteArraySerializer.class);
        KafkaTemplate<String, byte[]> byteTemplate =
                new KafkaTemplate<>(new DefaultKafkaProducerFactory<>(producerProps));

        Map<String, Object> props = KafkaTestUtils.consumerProps(kafka.getBootstrapServers(), "test-dlq-group", false);
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, ByteArrayDeserializer.class);
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");

        Consumer<String, byte[]> dltConsumer = new DefaultKafkaConsumerFactory<String, byte[]>(props).createConsumer();
        dltConsumer.subscribe(List.of(dltTopic));

        byte[] invalidMessage = "abobus".getBytes(StandardCharsets.UTF_8);
        byteTemplate.send(topicName, "1", invalidMessage);

        ConsumerRecord<String, byte[]> record =
                KafkaTestUtils.getSingleRecord(dltConsumer, dltTopic, Duration.ofSeconds(20));
        assertThat(record.value()).isEqualTo("abobus".getBytes(StandardCharsets.UTF_8));

        dltConsumer.close();
    }
}
