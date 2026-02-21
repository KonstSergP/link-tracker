package backend.academy.linktracker.bot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.bot.command.HelpCommandHandler;
import backend.academy.linktracker.bot.command.StartCommandHandler;
import backend.academy.linktracker.bot.command.UnknownCommandHandler;
import backend.academy.linktracker.bot.repository.UserRepository;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.SendMessage;
import com.pengrad.telegrambot.utility.BotUtils;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BotBaseCommandsTest {

    private StartCommandHandler startCommandHandler;
    private HelpCommandHandler helpCommandHandler;
    private UnknownCommandHandler unknownCommandHandler;
    private UserRepository userRepositoryMock;

    @BeforeEach
    void setUp() {
        userRepositoryMock = mock(UserRepository.class);
        startCommandHandler = new StartCommandHandler(userRepositoryMock);
        unknownCommandHandler = new UnknownCommandHandler();
        helpCommandHandler = new HelpCommandHandler(List.of(startCommandHandler));
    }

    @Test
    @DisplayName("POS: При получении /start бот отвечает приветственным сообщением")
    void shouldHandleStartCommand() {
        Update update = createUpdateExample("/start");
        when(userRepositoryMock.isUserRegistered(12345L)).thenReturn(false);

        SendMessage response = startCommandHandler.handle(update);

        assertEquals(12345L, response.getChatId());
        assertTrue(response.getText().contains("Добро пожаловать"));
        verify(userRepositoryMock, times(1)).registerUser(12345L);
    }

    @Test
    @DisplayName("POS: При получении /help бот отвечает описанием команд")
    void shouldHandleHelpCommand() {
        Update update = createUpdateExample("/help");

        SendMessage response = helpCommandHandler.handle(update);

        String responseText = response.getText();
        assertEquals(12345L, response.getChatId());
        assertTrue(responseText.contains("Доступные команды:"));
        assertTrue(responseText.contains("/start"));
        assertTrue(responseText.contains("/help"));
    }

    @Test
    @DisplayName("NEG: При получении неизвестной команды бот отвечает сообщением об ошибке")
    void shouldHandleUnknownCommand() {
        Update update = createUpdateExample("/abracadabra");

        SendMessage response = unknownCommandHandler.handle(update);

        String responseText = response.getText();
        assertEquals(12345L, response.getChatId());
        assertTrue(responseText.contains("Неизвестная команда"));
        assertTrue(responseText.contains("/help"));
    }

    private Update createUpdateExample(String text) {
        String json = String.format("""
            {
              "message": {
                "chat": {
                  "id": 12345
                },
                "text": "%s"
              }
            }
            """, text);
        return BotUtils.parseUpdate(json);
    }
}
