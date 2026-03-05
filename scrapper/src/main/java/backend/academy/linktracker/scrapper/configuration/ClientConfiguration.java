package backend.academy.linktracker.scrapper.configuration;

import backend.academy.linktracker.scrapper.client.GitHubClient;
import backend.academy.linktracker.scrapper.client.StackOverflowClient;
import backend.academy.linktracker.scrapper.properties.BotProperties;
import backend.academy.linktracker.scrapper.properties.GithubProperties;
import backend.academy.linktracker.scrapper.properties.StackoverflowProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
@RequiredArgsConstructor
public class ClientConfiguration {

    private final BotProperties botProperties;
    private final GithubProperties githubProperties;
    private final StackoverflowProperties stackoverflowProperties;

    @Bean("bot")
    public RestClient botRestClient() {
        return RestClient.builder().baseUrl(botProperties.getUrl()).build();
    }

    @Bean("github")
    public RestClient githubRestClient() {
        return RestClient.builder().baseUrl(githubProperties.getUrl()).build();
    }

    @Bean("stackoverflow")
    public RestClient stackoverflowRestClient() {
        return RestClient.builder().baseUrl(stackoverflowProperties.getUrl()).build();
    }
}
