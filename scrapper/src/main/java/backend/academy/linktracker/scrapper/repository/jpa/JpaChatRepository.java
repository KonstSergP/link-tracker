package backend.academy.linktracker.scrapper.repository.jpa;

import backend.academy.linktracker.scrapper.repository.ChatRepository;
import backend.academy.linktracker.scrapper.repository.jpa.entity.ChatDbEntity;
import backend.academy.linktracker.scrapper.repository.jpa.interfaces.JpaChatInterface;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.database", name = "access-type", havingValue = "orm")
public class JpaChatRepository implements ChatRepository {

    private final JpaChatInterface chatRepo;

    @Override
    public boolean isChatRegistered(Long chatId) {
        return chatRepo.existsById(chatId);
    }

    @Override
    public void registerChat(Long chatId) {
        ChatDbEntity chat = new ChatDbEntity();
        chat.setId(chatId);
        chatRepo.save(chat);
    }

    @Override
    public void removeChat(Long chatId) {
        chatRepo.deleteById(chatId);
    }
}
