package backend.academy.linktracker.scrapper.configuration;

import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static org.springframework.util.StringUtils.hasText;
import static org.springframework.web.util.UriComponentsBuilder.fromUri;

import backend.academy.linktracker.scrapper.properties.BotProperties;
import backend.academy.linktracker.scrapper.properties.GithubProperties;
import backend.academy.linktracker.scrapper.properties.StackoverflowProperties;
import java.net.URI;
import java.time.Duration;

import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.http.client.support.HttpRequestWrapper;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

@Configuration
@RequiredArgsConstructor
public class ClientConfiguration {

    private final BotProperties botProperties;
    private final GithubProperties githubProperties;
    private final StackoverflowProperties stackoverflowProperties;

    @Bean("bot")
    @ConditionalOnProperty(prefix = "app.bot", name = "client-type", havingValue = "http", matchIfMissing = true)
    public RestClient botRestClient() {
        var factory = new JdkClientHttpRequestFactory();
        factory.setReadTimeout(Duration.ofMillis(botProperties.getTimeoutMs()));
        return RestClient.builder()
                .baseUrl(botProperties.getUrl())
                .requestFactory(factory)
                .build();
    }

    @Bean("github")
    public RestClient githubRestClient() {
        var factory = new JdkClientHttpRequestFactory();
        factory.setReadTimeout(Duration.ofMillis(githubProperties.getTimeoutMs()));
        var builder = RestClient.builder().baseUrl(githubProperties.getUrl()).requestFactory(factory);

        if (hasText(githubProperties.getToken())) {
            builder.defaultHeader(AUTHORIZATION, "Bearer " + githubProperties.getToken());
        }

        return builder.build();
    }

    @Bean("stackoverflow")
    public RestClient stackoverflowRestClient() {
        var factory = new JdkClientHttpRequestFactory();
        factory.setReadTimeout(Duration.ofMillis(stackoverflowProperties.getTimeoutMs()));
        var builder =
                RestClient.builder().baseUrl(stackoverflowProperties.getUrl()).requestFactory(factory);

        if (hasText(stackoverflowProperties.getKey()) || hasText(stackoverflowProperties.getAccessToken())) {
            builder.requestInterceptor((request, body, execution) -> {
                UriComponentsBuilder uriBuilder = fromUri(request.getURI());
                if (hasText(stackoverflowProperties.getKey())) {
                    uriBuilder.queryParam("key", stackoverflowProperties.getKey());
                }
                if (hasText(stackoverflowProperties.getAccessToken())) {
                    uriBuilder.queryParam("access_token", stackoverflowProperties.getAccessToken());
                }
                HttpRequest modifiedRequest = new HttpRequestWrapper(request) {
                    @Override
                    public @NotNull URI getURI() {
                        return uriBuilder.build().toUri();
                    }
                };

                return execution.execute(modifiedRequest, body);
            });
        }
        return builder.build();
    }
}
