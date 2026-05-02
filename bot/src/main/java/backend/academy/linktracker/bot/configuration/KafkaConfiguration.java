package backend.academy.linktracker.bot.configuration;

import backend.academy.linktracker.LinkUpdateEvent;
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

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

@Configuration
@ConditionalOnProperty(prefix = "app.scrapper", name = "api-type", havingValue = "kafka")
public class KafkaConfiguration {

    @Bean
    public CommonErrorHandler errorHandler(
            KafkaTemplate<String, Object> avroTemplate, ProducerFactory<String, Object> producerFactory) {

        // 1. Создаем отдельный шаблон специально для сырых байт (мусора)
        Map<String, Object> bytesProps = new HashMap<>(producerFactory.getConfigurationProperties());
        bytesProps.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, ByteArraySerializer.class);
        KafkaTemplate<String, byte[]> bytesTemplate =
                new KafkaTemplate<>(new DefaultKafkaProducerFactory<>(bytesProps));

        // 2. Настраиваем умный роутинг: какой шаблон использовать для какого типа сломанных данных
        Map<Class<?>, KafkaTemplate<?, ?>> templates = new LinkedHashMap<>();

        // Если пришел мусор (ошибка десериализации) -> шлем как сырые байты
        templates.put(byte[].class, bytesTemplate);

        // Если пришло нормальное Avro, но оно не прошло валидацию -> шлем через Avro
        templates.put(LinkUpdateEvent.class, avroTemplate);

        // Фоллбэк по умолчанию
        templates.put(Object.class, avroTemplate);

        // 3. Отдаем карту шаблонов в Recoverer
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(templates);
        recoverer.setRetainExceptionHeader(true);

        return new DefaultErrorHandler(recoverer);
    }
}
