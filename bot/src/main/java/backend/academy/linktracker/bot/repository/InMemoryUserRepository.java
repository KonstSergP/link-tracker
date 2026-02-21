package backend.academy.linktracker.bot.repository;

import static java.util.concurrent.ConcurrentHashMap.newKeySet;

import java.util.Set;
import org.springframework.stereotype.Repository;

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
