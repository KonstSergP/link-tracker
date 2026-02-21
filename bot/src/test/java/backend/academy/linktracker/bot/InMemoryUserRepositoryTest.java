package backend.academy.linktracker.bot;

import backend.academy.linktracker.bot.repository.InMemoryUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class InMemoryUserRepositoryTest {

    private InMemoryUserRepository userRepository;

    @BeforeEach
    void setUp() {
        userRepository = new InMemoryUserRepository();
    }

    @Test
    void unregisteredSearch() {
        var isReg = userRepository.isUserRegistered(12345L);
        assertFalse(isReg);
    }

    @Test
    void registerAndSearch() {
        userRepository.registerUser(12345L);
        userRepository.registerUser(12346L);
        assertTrue(userRepository.isUserRegistered(12345L));
        assertTrue(userRepository.isUserRegistered(12346L));
        assertFalse(userRepository.isUserRegistered(12347L));
    }
}
