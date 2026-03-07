package backend.academy.linktracker.scrapper.repository;

import static java.util.concurrent.ConcurrentHashMap.newKeySet;

import java.util.Set;
import org.springframework.stereotype.Repository;

@Repository
public class InMemoryChatRepository implements ChatRepository {

    private final Set<Long> registeredChats = newKeySet();

    @Override
    public boolean isChatRegistered(Long id) {
        return registeredChats.contains(id);
    }

    @Override
    public void registerChat(Long id) {
        registeredChats.add(id);
    }

    @Override
    public void removeChat(Long id) {
        registeredChats.remove(id);
    }
}
