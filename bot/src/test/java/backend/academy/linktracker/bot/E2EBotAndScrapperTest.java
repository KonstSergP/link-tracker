package backend.academy.linktracker.bot;

import liquibase.Contexts;
import liquibase.LabelExpression;
import liquibase.Liquibase;
import liquibase.database.Database;
import liquibase.database.DatabaseFactory;
import liquibase.database.jvm.JdbcConnection;
import liquibase.resource.DirectoryResourceAccessor;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.images.builder.ImageFromDockerfile;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.MediaType.APPLICATION_JSON;

@Slf4j
@Testcontainers
public class E2EBotAndScrapperTest {

    static Network network = Network.newNetwork();

    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16")
            .withNetwork(network)
            .withNetworkAliases("postgres")
            .withDatabaseName("linktracker")
            .withUsername("postgres")
            .withPassword("postgres");

    @Container
    static GenericContainer<?> scrapper = new GenericContainer<>(
                    new ImageFromDockerfile().withFileFromPath(".", getModulePath("scrapper")))
            .withNetwork(network)
            .withNetworkAliases("scrapper")
            .withExposedPorts(8081)
            .dependsOn(postgres)
            .waitingFor(Wait.forListeningPort().withStartupTimeout(Duration.ofSeconds(60)))
            .withEnv("SPRING_DATASOURCE_URL", "jdbc:postgresql://postgres:5432/linktracker")
            .withEnv("SPRING_DATASOURCE_USERNAME", "postgres")
            .withEnv("SPRING_DATASOURCE_PASSWORD", "postgres");

    @Container
    static GenericContainer<?> bot = new GenericContainer<>(
                    new ImageFromDockerfile().withFileFromPath(".", getModulePath("bot")))
            .withNetwork(network)
            .dependsOn(scrapper)
            .withExposedPorts(8080)
            .waitingFor(Wait.forListeningPort().withStartupTimeout(Duration.ofSeconds(60)))
            .withEnv("TELEGRAM_TOKEN", "dummy_token")
            .withEnv("APP_SCRAPPER_URL", "http://scrapper:8081")
            .withEnv("APP_SCRAPPER_CLIENT_TYPE", "http");

    @BeforeAll
    static void setupDatabase() throws Exception {
        Connection connection =
                DriverManager.getConnection(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
        Database database =
                DatabaseFactory.getInstance().findCorrectDatabaseImplementation(new JdbcConnection(connection));

        File rootDir = new File("../migrations").getAbsoluteFile();
        DirectoryResourceAccessor resourceAccessor = new DirectoryResourceAccessor(rootDir);
        Liquibase liquibase = new Liquibase("master.xml", resourceAccessor, database);

        liquibase.update(new Contexts(), new LabelExpression());
    }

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
        assertThat(response).contains("java");
    }

    private static Path getModulePath(String moduleName) {
        Path path = Paths.get(moduleName);
        if (path.toFile().exists()) {
            return path;
        }
        return Paths.get("../" + moduleName);
    }
}
