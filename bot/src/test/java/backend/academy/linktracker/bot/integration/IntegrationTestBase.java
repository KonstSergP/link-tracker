package backend.academy.linktracker.bot.integration;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import liquibase.Contexts;
import liquibase.LabelExpression;
import liquibase.Liquibase;
import liquibase.database.Database;
import liquibase.database.DatabaseFactory;
import liquibase.database.jvm.JdbcConnection;
import liquibase.resource.DirectoryResourceAccessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.testcontainers.containers.Network;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.postgresql.PostgreSQLContainer;

public class IntegrationTestBase {

    static Network network = Network.newNetwork();

    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16")
            .withNetwork(network)
            .withNetworkAliases("postgres")
            .withDatabaseName("linktracker")
            .withUsername("postgres")
            .withPassword("postgres");

    static {
        postgres.start();
    }

    @Configuration
    public static class SpringLiquibaseConfiguration {
        @Bean
        public Liquibase liquibase() throws Exception {
            Connection connection =
                    DriverManager.getConnection(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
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
