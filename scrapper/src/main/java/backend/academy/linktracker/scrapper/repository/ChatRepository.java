package backend.academy.linktracker.scrapper.repository;

public interface ChatRepository {
    boolean isChatRegistered(Long chatId);

    void registerChat(Long chatId);

    void removeChat(Long chatId);
}
