package backend.academy.linktracker.bot.repository;

public interface UserRepository {
    boolean isUserRegistered(long chatId);

    void registerUser(long chatId);
}
