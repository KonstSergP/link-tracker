package backend.academy.linktracker.bot.integration;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.time.Duration;

import liquibase.Contexts;
import liquibase.LabelExpression;
import liquibase.Liquibase;
import liquibase.database.Database;
import liquibase.database.DatabaseFactory;
import liquibase.database.jvm.JdbcConnection;
import liquibase.resource.DirectoryResourceAccessor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.Network;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.kafka.ConfluentKafkaContainer;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import javax.sql.DataSource;

@SpringBootTest
public class IntegrationTestBase {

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

    static {
        postgres.start();
        kafka.start();
    }

    @DynamicPropertySource
    static void kafkaProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers);
    }

    @Configuration
    public static class SpringLiquibaseConfiguration {
        @Bean
        public Liquibase liquibase(
                @Value("${spring.datasource.url}") String url,
                @Value("${spring.datasource.username}") String username,
                @Value("${spring.datasource.password}") String password)
                throws Exception {
            Connection connection = DriverManager.getConnection(url, username, password);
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
