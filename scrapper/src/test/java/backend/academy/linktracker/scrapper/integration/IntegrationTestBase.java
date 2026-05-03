package backend.academy.linktracker.scrapper.integration;

import java.io.File;
import java.sql.Connection;
import java.time.Duration;
import javax.sql.DataSource;

import com.redis.testcontainers.RedisContainer;
import liquibase.Contexts;
import liquibase.LabelExpression;
import liquibase.Liquibase;
import liquibase.database.Database;
import liquibase.database.DatabaseFactory;
import liquibase.database.jvm.JdbcConnection;
import liquibase.resource.DirectoryResourceAccessor;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.testcontainers.containers.Network;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.kafka.ConfluentKafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest
public class IntegrationTestBase {

    static Network network = Network.newNetwork();

    @ServiceConnection
    public static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16")
            .withNetwork(network)
            .withNetworkAliases("postgres")
            .withDatabaseName("linktracker")
            .withUsername("postgres")
            .withPassword("postgres");

    @ServiceConnection
    public static ConfluentKafkaContainer kafka = new ConfluentKafkaContainer("confluentinc/cp-kafka:7.8.0")
            .withNetwork(network)
            .waitingFor(Wait.forListeningPort().withStartupTimeout(Duration.ofSeconds(60)));

    @ServiceConnection
    public static RedisContainer redis = new RedisContainer("bitnami/valkey:latest")
            .withNetwork(network)
            .withEnv("VALKEY_REPLICATION_MODE", "primary")
            .withEnv("ALLOW_EMPTY_PASSWORD", "yes")
            .waitingFor(Wait.forListeningPort().withStartupTimeout(Duration.ofSeconds(60)));

    @Configuration
    public static class SpringLiquibaseConfiguration {
        @Bean
        public Liquibase liquibase(DataSource dataSource) throws Exception {
            Connection connection = dataSource.getConnection();
            Database database =
                    DatabaseFactory.getInstance().findCorrectDatabaseImplementation(new JdbcConnection(connection));

            File rootDir = new File("../migrations").getAbsoluteFile();
            DirectoryResourceAccessor resourceAccessor = new DirectoryResourceAccessor(rootDir);
            Liquibase liquibase = new Liquibase("master.xml", resourceAccessor, database);

            liquibase.update(new Contexts(), new LabelExpression());
            return liquibase;
        }
    }
}
