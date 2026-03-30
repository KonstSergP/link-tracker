package backend.academy.linktracker.scrapper.repository;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.scrapper.integration.IntegrationTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

@Transactional
public abstract class ChatRepositoryTest extends IntegrationTestBase {

    @Autowired
    private ChatRepository chatRepository;

    @Test
    void isChatRegistered_returnsFalseForNonExistentChat() {
        assertThat(chatRepository.isChatRegistered(999L)).isFalse();
    }

    @Test
    void registerChat_shouldInsertChat() {
        Long chatId = 123L;
        assertThat(chatRepository.isChatRegistered(chatId)).isFalse();

        chatRepository.registerChat(chatId);
        assertThat(chatRepository.isChatRegistered(chatId)).isTrue();
    }

    @Test
    void removeChat_shouldDeleteChat() {
        Long chatId = 789L;
        chatRepository.registerChat(chatId);
        assertThat(chatRepository.isChatRegistered(chatId)).isTrue();

        chatRepository.removeChat(chatId);
        assertThat(chatRepository.isChatRegistered(chatId)).isFalse();
    }

    @Test
    void registerChat_shouldNotDuplicate() {
        Long chatId = 456L;
        chatRepository.registerChat(chatId);
        chatRepository.registerChat(chatId);
        chatRepository.removeChat(chatId);

        assertThat(chatRepository.isChatRegistered(chatId)).isFalse();
    }
}
