package backend.academy.linktracker.scrapper.repository.jpa.interfaces;


import backend.academy.linktracker.scrapper.repository.jpa.entity.ChatEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JpaChatInterface extends JpaRepository<ChatEntity, Long> {}
