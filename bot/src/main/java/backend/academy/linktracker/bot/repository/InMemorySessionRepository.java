package backend.academy.linktracker.bot.repository;

import backend.academy.linktracker.bot.model.Session;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

@Repository
public class InMemorySessionRepository implements SessionRepository {
    private final Map<Long, Session> states = new ConcurrentHashMap<>();

    @Override
    public void setSession(long chatId, Session session) {
        states.put(chatId, session);
    }

    @Override
    public Session getSession(long chatId) {
        return states.get(chatId);
    }

    @Override
    public void clearSession(long chatId) {
        states.remove(chatId);
    }
}
