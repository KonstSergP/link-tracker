package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.exception.ChatAlreadyExistsException;
import backend.academy.linktracker.scrapper.exception.ChatNotExistException;
import backend.academy.linktracker.scrapper.repository.ChatRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class TgChatService {

    private final ChatRepository chatRepository;

    public void register(long chatId) {
        if (chatRepository.isChatRegistered(chatId)) {
            throw new ChatAlreadyExistsException();
        }
        chatRepository.registerChat(chatId);
    }

    public void unregister(long chatId) {
        if (!chatRepository.isChatRegistered(chatId)) {
            throw new ChatNotExistException();
        }
        chatRepository.removeChat(chatId);
    }

    public boolean isChatRegistered(long chatId) {
        return chatRepository.isChatRegistered(chatId);
    }
}
