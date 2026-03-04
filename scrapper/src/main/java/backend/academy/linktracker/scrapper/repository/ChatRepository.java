package backend.academy.linktracker.scrapper.repository;

public interface ChatRepository {
    boolean isChatRegistered(Long id);

    void registerChat(Long id);

    void removeChat(Long id);
}
