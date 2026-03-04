package backend.academy.linktracker.scrapper.repository;

import org.springframework.stereotype.Repository;
import java.util.Set;

import static java.util.concurrent.ConcurrentHashMap.newKeySet;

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
