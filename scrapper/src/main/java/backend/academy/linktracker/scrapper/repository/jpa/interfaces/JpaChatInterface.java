package backend.academy.linktracker.scrapper.repository.jpa.interfaces;

import backend.academy.linktracker.scrapper.repository.jpa.entity.ChatDbEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JpaChatInterface extends JpaRepository<ChatDbEntity, Long> {}
