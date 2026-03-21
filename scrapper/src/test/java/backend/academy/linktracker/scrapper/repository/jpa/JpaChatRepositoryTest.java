package backend.academy.linktracker.scrapper.repository.jpa;

import backend.academy.linktracker.scrapper.repository.ChatRepositoryTest;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "app.database.access-type=orm")
public class JpaChatRepositoryTest extends ChatRepositoryTest {}
