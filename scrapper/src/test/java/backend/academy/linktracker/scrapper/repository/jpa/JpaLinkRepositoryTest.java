package backend.academy.linktracker.scrapper.repository.jpa;

import backend.academy.linktracker.scrapper.repository.LinkRepositoryTest;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "app.database.access-type=orm")
public class JpaLinkRepositoryTest extends LinkRepositoryTest {
    @PersistenceContext
    private EntityManager entityManager;

    @Override
    protected void flushIfNeeded() {
        entityManager.flush();
        entityManager.clear();
    }
}
