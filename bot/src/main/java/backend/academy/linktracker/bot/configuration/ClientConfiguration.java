package backend.academy.linktracker.bot.configuration;

import backend.academy.linktracker.bot.properties.ScrapperProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.scrapper", name = "client-type", havingValue = "http", matchIfMissing = true)
public class ClientConfiguration {

    private final ScrapperProperties props;

    @Bean
    public RestClient scrapperRestClient() {
        var factory = new JdkClientHttpRequestFactory();
        factory.setReadTimeout(Duration.ofMillis(props.getTimeoutMs()));
        return RestClient.builder()
                .baseUrl(props.getUrl())
                .requestFactory(factory)
                .build();
    }
}
