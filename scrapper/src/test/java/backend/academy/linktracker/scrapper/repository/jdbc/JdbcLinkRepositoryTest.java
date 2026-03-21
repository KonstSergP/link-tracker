package backend.academy.linktracker.scrapper.repository.jdbc;

import backend.academy.linktracker.scrapper.repository.LinkRepositoryTest;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "app.database.access-type=jdbc")
public class JdbcLinkRepositoryTest extends LinkRepositoryTest {}
