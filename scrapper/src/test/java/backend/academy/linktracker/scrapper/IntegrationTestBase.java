package backend.academy.linktracker.scrapper;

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
import org.testcontainers.postgresql.PostgreSQLContainer;
import javax.sql.DataSource;
import java.io.File;
import java.sql.Connection;

@SpringBootTest
public class IntegrationTestBase {

    @ServiceConnection
    public static PostgreSQLContainer postgres;

    static {
        postgres = new PostgreSQLContainer("postgres:16")
                .withDatabaseName("scrapper-test")
                .withUsername("postgres")
                .withPassword("postgres");
        postgres.start();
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
