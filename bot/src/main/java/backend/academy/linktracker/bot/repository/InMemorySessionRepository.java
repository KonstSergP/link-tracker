package backend.academy.linktracker.bot.repository;

import backend.academy.linktracker.bot.model.Session;
import org.springframework.stereotype.Repository;
import java.util.HashMap;
import java.util.Map;

@Repository
public class InMemorySessionRepository implements SessionRepository {
    private final Map<Long, Session> states = new HashMap<>();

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
