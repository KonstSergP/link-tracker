package backend.academy.linktracker.ai;

import backend.academy.linktracker.ProcessedUpdateEvent;
import backend.academy.linktracker.RawUpdateEvent;
import io.confluent.kafka.serializers.KafkaAvroDeserializer;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.ByteArrayDeserializer;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.ConfluentKafkaContainer;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "ai-agent.grouping.window-ms=1000",
        "ai-agent.filtering.min-length=20",
        "ai-agent.prioritization.high-keywords=critical,urgent"
})
@Testcontainers
@ActiveProfiles("test")
class AiAgentIntegrationTest {

    @Container
    static final ConfluentKafkaContainer kafka = new ConfluentKafkaContainer("confluentinc/cp-kafka:7.8.0");

    @DynamicPropertySource
    static void overrideProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers);
        registry.add("spring.kafka.properties.schema.registry.url", () -> "mock://test-registry");
    }

    @Value("${ai-agent.kafka.topic-in}")
    private String topicIn;

    @Value("${ai-agent.kafka.topic-out}")
    private String topicOut;

    @TestConfiguration
    static class TopicConfig {
        @Bean
        public NewTopic rawUpdatesTopic(@Value("${ai-agent.kafka.topic-in}") String topicName) {
            return TopicBuilder.name(topicName).partitions(1).replicas(1).build();
        }

        @Bean
        public NewTopic rawUpdatesDltTopic(@Value("${ai-agent.kafka.topic-in}") String topicName) {
            return TopicBuilder.name(topicName + "-dlt")
                               .partitions(1)
                               .replicas(1)
                               .build();
        }

        @Bean
        public NewTopic processedUpdatesTopic(@Value("${ai-agent.kafka.topic-out}") String topicName) {
            return TopicBuilder.name(topicName).partitions(1).replicas(1).build();
        }
    }

    @Autowired
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Test
    void shouldProcessValidMessage() throws Exception {
        Map<String, Object> processedProps =
                KafkaTestUtils.consumerProps(kafka.getBootstrapServers(), "test-processed-group", false);
        processedProps.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        processedProps.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, KafkaAvroDeserializer.class);
        processedProps.put("schema.registry.url", "mock://test-registry");
        processedProps.put("specific.avro.reader", "true");
        processedProps.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");

        Consumer<String, ProcessedUpdateEvent> processedConsumer =
                new DefaultKafkaConsumerFactory<String, ProcessedUpdateEvent>(processedProps).createConsumer();
        processedConsumer.subscribe(List.of(topicOut));

        RawUpdateEvent rawUpdate = RawUpdateEvent.newBuilder()
                                                 .setId(100L)
                                                 .setUrl("https://github.com/test/repo")
                                                 .setDescription("Это critical сообщение от хорошего автора, которое должно получить HIGH приоритет.")
                                                 .setAuthor("valid-user")
                                                 .setTgChatIds(List.of(1L))
                                                 .build();

        kafkaTemplate
                .send(topicIn, String.valueOf(rawUpdate.getId()), rawUpdate)
                .get();

        ConsumerRecord<String, ProcessedUpdateEvent> record =
                KafkaTestUtils.getSingleRecord(processedConsumer, topicOut, Duration.ofSeconds(10));

        ProcessedUpdateEvent processed = record.value();

        assertThat(processed.getId()).isEqualTo(100L);
        assertThat(processed.getPriority().toString()).isEqualTo("HIGH");
        assertThat(processed.getDescription().toString()).contains("critical");

        processedConsumer.close();
    }

    @Test
    void shouldNotPublishFilteredMessage() throws Exception {
        Map<String, Object> processedProps =
                KafkaTestUtils.consumerProps(kafka.getBootstrapServers(), "test-filtered-group", false);
        processedProps.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        processedProps.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, KafkaAvroDeserializer.class);
        processedProps.put("schema.registry.url", "mock://test-registry");
        processedProps.put("specific.avro.reader", "true");
        processedProps.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");

        Consumer<String, ProcessedUpdateEvent> processedConsumer =
                new DefaultKafkaConsumerFactory<String, ProcessedUpdateEvent>(processedProps).createConsumer();
        processedConsumer.subscribe(List.of(topicOut));

        RawUpdateEvent rawUpdate = RawUpdateEvent.newBuilder()
                                                 .setId(101L)
                                                 .setUrl("https://github.com/test/repo")
                                                 .setDescription("Too short")
                                                 .setAuthor("valid-user")
                                                 .setTgChatIds(List.of(1L))
                                                 .build();

        kafkaTemplate
                .send(topicIn, String.valueOf(rawUpdate.getId()), rawUpdate)
                .get();

        ConsumerRecords<String, ProcessedUpdateEvent> records =
                KafkaTestUtils.getRecords(processedConsumer, Duration.ofSeconds(3));

        assertThat(records.isEmpty()).isTrue();

        processedConsumer.close();
    }

    @Test
    void shouldSendPoisonPillToDlt() throws Exception {
        String dltTopic = topicIn + "-dlt";

        Map<String, Object> producerProps = KafkaTestUtils.producerProps(kafka.getBootstrapServers());
        producerProps.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        producerProps.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, ByteArraySerializer.class);
        KafkaTemplate<String, byte[]> badTemplate =
                new KafkaTemplate<>(new DefaultKafkaProducerFactory<>(producerProps));

        Map<String, Object> dltProps = KafkaTestUtils.consumerProps(kafka.getBootstrapServers(), "test-dlt", false);
        dltProps.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        dltProps.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, ByteArrayDeserializer.class);
        dltProps.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");

        Consumer<String, byte[]> dltConsumer =
                new DefaultKafkaConsumerFactory<String, byte[]>(dltProps).createConsumer();
        dltConsumer.subscribe(List.of(dltTopic));

        byte[] invalidMessage = "not-avro-json-garbage".getBytes(StandardCharsets.UTF_8);
        badTemplate.send(topicIn, "200", invalidMessage).get();

        ConsumerRecord<String, byte[]> record =
                KafkaTestUtils.getSingleRecord(dltConsumer, dltTopic, Duration.ofSeconds(20));

        assertThat(record.value()).isEqualTo(invalidMessage);

        dltConsumer.close();
    }
}
