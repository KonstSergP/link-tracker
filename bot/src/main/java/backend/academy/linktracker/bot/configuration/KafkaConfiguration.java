package backend.academy.linktracker.bot.configuration;

import backend.academy.linktracker.LinkUpdateEvent;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;

@Configuration
@ConditionalOnProperty(prefix = "app.scrapper", name = "api-type", havingValue = "kafka")
public class KafkaConfiguration {

    @Bean
    public CommonErrorHandler errorHandler(
            KafkaTemplate<String, Object> avroTemplate, ProducerFactory<String, Object> producerFactory) {

        Map<String, Object> bytesProps = new HashMap<>(producerFactory.getConfigurationProperties());
        bytesProps.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, ByteArraySerializer.class);
        KafkaTemplate<String, byte[]> bytesTemplate =
                new KafkaTemplate<>(new DefaultKafkaProducerFactory<>(bytesProps));

        Map<Class<?>, KafkaTemplate<?, ?>> templates = new LinkedHashMap<>();
        templates.put(byte[].class, bytesTemplate);
        templates.put(LinkUpdateEvent.class, avroTemplate);
        templates.put(Object.class, avroTemplate);

        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(templates);
        recoverer.setRetainExceptionHeader(true);

        return new DefaultErrorHandler(recoverer);
    }
}
