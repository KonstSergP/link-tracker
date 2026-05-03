package backend.academy.linktracker.bot.integration;

import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.time.Duration;

import com.redis.testcontainers.RedisContainer;
import liquibase.Contexts;
import liquibase.LabelExpression;
import liquibase.Liquibase;
import liquibase.database.Database;
import liquibase.database.DatabaseFactory;
import liquibase.database.jvm.JdbcConnection;
import liquibase.resource.DirectoryResourceAccessor;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.images.builder.ImageFromDockerfile;
import org.testcontainers.kafka.ConfluentKafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

public class E2ETestBase {

    static Network network = Network.newNetwork();

    public static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16")
            .withNetwork(network)
            .withNetworkAliases("postgres")
            .withDatabaseName("linktracker")
            .withUsername("postgres")
            .withPassword("postgres");

    public static ConfluentKafkaContainer kafka = new ConfluentKafkaContainer("confluentinc/cp-kafka:7.8.0")
            .withNetwork(network)
            .withNetworkAliases("kafka-test")
            .waitingFor(Wait.forListeningPort().withStartupTimeout(Duration.ofSeconds(60)));
    
    public static RedisContainer redis = new RedisContainer("bitnami/valkey:latest")
            .withNetwork(network)
            .withNetworkAliases("valkey")
            .withEnv("VALKEY_REPLICATION_MODE", "primary")
            .withEnv("VALKEY_PASSWORD", "my_password")
            .waitingFor(Wait.forListeningPort().withStartupTimeout(Duration.ofSeconds(60)));

    public static GenericContainer<?> scrapper = new GenericContainer<>(
                    new ImageFromDockerfile().withFileFromPath(".", getModulePath("scrapper")))
            .withNetwork(network)
            .withNetworkAliases("scrapper")
            .withExposedPorts(8081)
            .dependsOn(postgres, kafka)
            .waitingFor(Wait.forListeningPort().withStartupTimeout(Duration.ofSeconds(60)))
            .withEnv("SPRING_DATASOURCE_URL", "jdbc:postgresql://postgres:5432/linktracker")
            .withEnv("SPRING_DATASOURCE_USERNAME", "postgres")
            .withEnv("SPRING_DATASOURCE_PASSWORD", "postgres")
            .withEnv("KAFKA_BOOTSTRAP_SERVERS", "kafka-test:9092")
            .withEnv("APP_BOT_CLIENT_TYPE", "kafka")
            .withEnv("SPRING_KAFKA_PROPERTIES_SCHEMA_REGISTRY_URL", "mock://test-registry")
            .withEnv("REDIS_HOST", "valkey");

    public static GenericContainer<?> bot = new GenericContainer<>(
                    new ImageFromDockerfile().withFileFromPath(".", getModulePath("bot")))
            .withNetwork(network)
            .dependsOn(scrapper)
            .withExposedPorts(8080)
            .waitingFor(Wait.forListeningPort().withStartupTimeout(Duration.ofSeconds(60)))
            .withEnv("TELEGRAM_TOKEN", "dummy_token")
            .withEnv("APP_SCRAPPER_URL", "http://scrapper:8081")
            .withEnv("KAFKA_BOOTSTRAP_SERVERS", "kafka-test:9092")
            .withEnv("APP_SCRAPPER_API_TYPE", "kafka")
            .withEnv("SPRING_KAFKA_PROPERTIES_SCHEMA_REGISTRY_URL", "mock://test-registry");


    static {
        postgres.start();

        try (Connection connection =
                DriverManager.getConnection(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())) {
            Database database =
                    DatabaseFactory.getInstance().findCorrectDatabaseImplementation(new JdbcConnection(connection));
            File rootDir = new File("../migrations").getAbsoluteFile();
            DirectoryResourceAccessor resourceAccessor = new DirectoryResourceAccessor(rootDir);
            Liquibase liquibase = new Liquibase("master.xml", resourceAccessor, database);
            liquibase.update(new Contexts(), new LabelExpression());
        } catch (Exception e) {
            throw new RuntimeException("Миграции не применились", e);
        }

        kafka.start();
        redis.start();
        scrapper.start();
        bot.start();
    }

    private static Path getModulePath(String moduleName) {
        Path path = Paths.get(moduleName);
        if (path.toFile().exists()) {
            return path;
        }
        return Paths.get("../" + moduleName);
    }
}
