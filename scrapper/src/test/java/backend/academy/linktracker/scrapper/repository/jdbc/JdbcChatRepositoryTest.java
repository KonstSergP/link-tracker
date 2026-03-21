package backend.academy.linktracker.scrapper.repository.jdbc;

import backend.academy.linktracker.scrapper.repository.ChatRepositoryTest;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "app.database.access-type=jdbc")
public class JdbcChatRepositoryTest extends ChatRepositoryTest {}
