package backend.academy.linktracker.scrapper.configuration;

import backend.academy.linktracker.scrapper.properties.KafkaProperties;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.config.TopicConfig;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

import java.util.HashMap;
import java.util.Map;

@Configuration
@ConditionalOnProperty(prefix = "app.bot", name = "client-type", havingValue = "kafka")
@RequiredArgsConstructor
public class KafkaTopicConfiguration {

    private final KafkaProperties props;

    @Bean
    public NewTopic linkUpdatesTopic() {
        Map<String, String> configs = new HashMap<>();

        if (props.getReplicas() > 1) {
            configs.put(TopicConfig.MIN_IN_SYNC_REPLICAS_CONFIG, "2");
        }

        return TopicBuilder.name(props.getTopic())
                .partitions(props.getPartitions())
                .replicas(props.getReplicas())
                .configs(configs)
                .build();
    }
}
