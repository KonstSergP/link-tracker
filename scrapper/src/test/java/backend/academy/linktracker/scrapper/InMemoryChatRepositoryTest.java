package backend.academy.linktracker.scrapper;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.scrapper.repository.InMemoryChatRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class InMemoryChatRepositoryTest {

    private InMemoryChatRepository repository;

    @BeforeEach
    void setUp() {
        repository = new InMemoryChatRepository();
    }

    @Test
    void isChatRegistered_shouldReturnFalseForUnknownChat() {
        assertThat(repository.isChatRegistered(1L)).isFalse();
    }

    @Test
    void registerChat_shouldMakeChatRegistered() {
        repository.registerChat(1L);
        assertThat(repository.isChatRegistered(1L)).isTrue();
    }

    @Test
    void registerChat_shouldAllowMultipleRegistrations() {
        repository.registerChat(1L);
        repository.registerChat(1L);
        assertThat(repository.isChatRegistered(1L)).isTrue();
    }

    @Test
    void removeChat_shouldUnregisterChat() {
        repository.registerChat(1L);
        repository.removeChat(1L);
        assertThat(repository.isChatRegistered(1L)).isFalse();
    }

    @Test
    void removeChat_shouldDoNothingForUnknownChat() {
        repository.removeChat(999L);
        assertThat(repository.isChatRegistered(999L)).isFalse();
    }

    @Test
    void isChatRegistered_shouldWorkWithMultipleChats() {
        repository.registerChat(1L);
        repository.registerChat(2L);
        assertThat(repository.isChatRegistered(1L)).isTrue();
        assertThat(repository.isChatRegistered(2L)).isTrue();
        assertThat(repository.isChatRegistered(3L)).isFalse();
    }

    @Test
    void removeChat_shouldNotAffectOtherChats() {
        repository.registerChat(1L);
        repository.registerChat(2L);
        repository.removeChat(1L);
        assertThat(repository.isChatRegistered(1L)).isFalse();
        assertThat(repository.isChatRegistered(2L)).isTrue();
    }
}
