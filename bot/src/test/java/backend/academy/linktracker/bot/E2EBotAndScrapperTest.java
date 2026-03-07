package backend.academy.linktracker.bot;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.MediaType.APPLICATION_JSON;

import java.nio.file.Path;
import java.nio.file.Paths;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.images.builder.ImageFromDockerfile;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Slf4j
@Testcontainers
public class E2EBotAndScrapperTest {

    static Network network = Network.newNetwork();

    private static Path getModulePath(String moduleName) {
        Path path = Paths.get(moduleName);
        if (path.toFile().exists()) {
            return path;
        }
        return Paths.get("../" + moduleName);
    }

    @Container
    static GenericContainer<?> scrapper = new GenericContainer<>(
                    new ImageFromDockerfile().withFileFromPath(".", getModulePath("scrapper")))
            .withNetwork(network)
            .withNetworkAliases("scrapper")
            .withExposedPorts(8081);

    @Container
    static GenericContainer<?> bot = new GenericContainer<>(
                    new ImageFromDockerfile().withFileFromPath(".", getModulePath("bot")))
            .withNetwork(network)
            .dependsOn(scrapper)
            .withEnv("SPRING_PROFILES_ACTIVE", "test")
            .withEnv("TELEGRAM_TOKEN", "dummy_token")
            .withEnv("APP_SCRAPPER_URL", "http://scrapper:8081")
            .withEnv("APP_SCRAPPER_CLIENT_TYPE", "http")
            .withExposedPorts(8080);

    @Test
    void testBotUpdatesEndpoint() {
        String botUrl = "http://localhost:" + bot.getMappedPort(8080);
        RestClient botClient = RestClient.create(botUrl);

        var response = botClient
                .post()
                .uri("/updates")
                .contentType(APPLICATION_JSON)
                .body("""
                    {
                      "id": 1,
                      "url": "https://github.com/test/repo",
                      "description": "Новый коммит",
                      "tgChatIds": [1]
                    }
                    """)
                .retrieve()
                .toBodilessEntity();

        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();

        var exception = assertThrows(HttpClientErrorException.class, () -> {
            botClient
                    .post()
                    .uri("/updates")
                    .contentType(APPLICATION_JSON)
                    .body("{}")
                    .retrieve()
                    .toBodilessEntity();
        });
        assertThat(exception.getStatusCode().is4xxClientError()).isTrue();
    }

    @Test
    void testScrapperEndpoints() {
        String scrapperUrl = "http://localhost:" + scrapper.getMappedPort(8081);
        RestClient scrapperClient = RestClient.create(scrapperUrl);

        scrapperClient.post().uri("/tg-chat/1").retrieve().toBodilessEntity();

        scrapperClient
                .post()
                .uri("/links")
                .header("Tg-Chat-Id", "1")
                .contentType(APPLICATION_JSON)
                .body("""
                    {
                      "link": "https://github.com/test/repo",
                      "tags": ["java", "spring"]
                    }
                    """)
                .retrieve()
                .toBodilessEntity();

        String response = scrapperClient
                .method(GET)
                .uri("/links")
                .header("Tg-Chat-Id", "1")
                .retrieve()
                .body(String.class);

        assertThat(response).contains("https://github.com/test/repo");
    }
}
