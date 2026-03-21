package backend.academy.linktracker.scrapper.repository.jdbc; // Отдельный пакет!

import backend.academy.linktracker.scrapper.repository.ChatRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.database", name = "access-type", havingValue = "jdbc", matchIfMissing = true)
public class JdbcChatRepository implements ChatRepository {

    private final JdbcClient jdbcClient;

    @Override
    public boolean isChatRegistered(Long chatId) {
        Integer count = jdbcClient
                .sql("SELECT count(*) FROM chats WHERE id = ?")
                .param(chatId)
                .query(Integer.class)
                .single();
        return count > 0;
    }

    @Override
    public void registerChat(Long chatId) {
        jdbcClient
                .sql("INSERT INTO chats (id) VALUES (?) ON CONFLICT DO NOTHING")
                .param(chatId)
                .update();
    }

    @Override
    public void removeChat(Long chatId) {
        jdbcClient.sql("DELETE FROM chats WHERE id = ?").param(chatId).update();
    }
}
