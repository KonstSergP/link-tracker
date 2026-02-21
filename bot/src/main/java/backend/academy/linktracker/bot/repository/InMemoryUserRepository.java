package backend.academy.linktracker.bot.repository;

import org.springframework.stereotype.Repository;
import java.util.Set;
import static java.util.concurrent.ConcurrentHashMap.newKeySet;

@Repository
public class InMemoryUserRepository implements UserRepository {

    private final Set<Long> registeredUsers = newKeySet();

    @Override
    public boolean isUserRegistered(long chatId) {
        return registeredUsers.contains(chatId);
    }

    @Override
    public void registerUser(long chatId) {
        registeredUsers.add(chatId);
    }
}
