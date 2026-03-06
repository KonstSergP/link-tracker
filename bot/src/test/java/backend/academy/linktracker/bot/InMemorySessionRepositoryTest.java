package backend.academy.linktracker.bot;

import backend.academy.linktracker.bot.model.Session;
import backend.academy.linktracker.bot.model.UserState;
import backend.academy.linktracker.bot.repository.InMemorySessionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static backend.academy.linktracker.bot.model.UserState.WAITING_FOR_TAGS;
import static backend.academy.linktracker.bot.model.UserState.WAITING_FOR_URL;
import static org.assertj.core.api.Assertions.assertThat;

class InMemorySessionRepositoryTest {

    private InMemorySessionRepository repository;

    @BeforeEach
    void setUp() {
        repository = new InMemorySessionRepository();
    }

    @Test
    void getSession_shouldReturnNullForUnknownChat() {
        assertThat(repository.getSession(123L)).isNull();
    }

    @Test
    void setSession_shouldStoreSession() {
        Session session = new Session(WAITING_FOR_URL, "http://example.com");
        repository.setSession(42L, session);

        Session retrieved = repository.getSession(42L);
        assertThat(retrieved).isNotNull();
        assertThat(retrieved.getState()).isEqualTo(WAITING_FOR_URL);
        assertThat(retrieved.getUrl()).isEqualTo("http://example.com");
    }

    @Test
    void setSession_shouldOverwriteExistingSession() {
        Session first = new Session(WAITING_FOR_URL, "http://first.com");
        repository.setSession(42L, first);

        Session second = new Session(WAITING_FOR_TAGS, "http://second.com");
        repository.setSession(42L, second);

        Session retrieved = repository.getSession(42L);
        assertThat(retrieved.getState()).isEqualTo(WAITING_FOR_TAGS);
        assertThat(retrieved.getUrl()).isEqualTo("http://second.com");
    }

    @Test
    void clearSession_shouldRemoveSession() {
        Session session = new Session(UserState.IDLE, null);
        repository.setSession(42L, session);
        assertThat(repository.getSession(42L)).isNotNull();

        repository.clearSession(42L);
        assertThat(repository.getSession(42L)).isNull();
    }

    @Test
    void clearSession_shouldDoNothingForUnknownChat() {
        repository.setSession(1L, new Session(UserState.IDLE, null));
        repository.clearSession(99L);
        assertThat(repository.getSession(1L)).isNotNull();
    }
}
