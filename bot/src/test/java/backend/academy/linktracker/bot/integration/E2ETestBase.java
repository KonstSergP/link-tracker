package backend.academy.linktracker.bot.integration;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.images.builder.ImageFromDockerfile;
import org.testcontainers.junit.jupiter.Container;

public class E2ETestBase extends IntegrationTestBase {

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
            .withEnv("SPRING_DATASOURCE_PASSWORD", "postgres")
            .withEnv("KAFKA_BOOTSTRAP_SERVERS", "kafka:9092")
            .withEnv("APP_BOT_CLIENT_TYPE", "kafka");

    @Container
    static GenericContainer<?> bot = new GenericContainer<>(
                    new ImageFromDockerfile().withFileFromPath(".", getModulePath("bot")))
            .withNetwork(network)
            .dependsOn(scrapper)
            .withExposedPorts(8080)
            .waitingFor(Wait.forListeningPort().withStartupTimeout(Duration.ofSeconds(60)))
            .withEnv("TELEGRAM_TOKEN", "dummy_token")
            .withEnv("APP_SCRAPPER_URL", "http://scrapper:8081")
            .withEnv("APP_SCRAPPER_CLIENT_TYPE", "http")
            .withEnv("KAFKA_BOOTSTRAP_SERVERS", "kafka:9092")
            .withEnv("APP_SCRAPPER_API_TYPE", "kafka");

    static {
        bot.start();
        scrapper.start();
    }

    private static Path getModulePath(String moduleName) {
        Path path = Paths.get(moduleName);
        if (path.toFile().exists()) {
            return path;
        }
        return Paths.get("../" + moduleName);
    }
}
