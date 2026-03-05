package backend.academy.linktracker.bot.configuration;

import backend.academy.linktracker.bot.properties.ScrapperProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
@RequiredArgsConstructor
public class ClientConfiguration {

    private final ScrapperProperties scrapperProperties;

    @Bean
    public RestClient scrapperRestClient() {
        return RestClient.builder().baseUrl(scrapperProperties.getUrl()).build();
    }
}
