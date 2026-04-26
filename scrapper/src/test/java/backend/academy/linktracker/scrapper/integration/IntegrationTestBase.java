package backend.academy.linktracker.scrapper.integration;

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
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import javax.sql.DataSource;
import java.io.File;
import java.sql.Connection;
import java.time.Duration;

@SpringBootTest(properties = {"app.bot.client-type=kafka", "app.kafka.partitions=1", "app.kafka.replicas=1"})
public class IntegrationTestBase {

    @ServiceConnection
    public static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16")
            .withDatabaseName("scrapper-test")
            .withUsername("postgres")
            .withPassword("postgres");

    @ServiceConnection
    public static KafkaContainer kafka = new KafkaContainer(
                    DockerImageName.parse("confluentinc/cp-kafka:7.8.0").asCompatibleSubstituteFor("apache/kafka"))
            .waitingFor(Wait.forListeningPort().withStartupTimeout(Duration.ofSeconds(60)));

    static {
        postgres.start();
        kafka.start();
    }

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
