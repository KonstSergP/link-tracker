package backend.academy.linktracker.bot;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import backend.academy.linktracker.bot.client.ScrapperClient;
import backend.academy.linktracker.bot.dto.BotResponse;
import backend.academy.linktracker.bot.exception.ChatAlreadyExistsException;
import backend.academy.linktracker.bot.handler.HelpCommandHandler;
import backend.academy.linktracker.bot.handler.StartCommandHandler;
import backend.academy.linktracker.bot.handler.UnknownCommandHandler;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.utility.BotUtils;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BotBaseCommandsTest {

    private StartCommandHandler startCommandHandler;
    private HelpCommandHandler helpCommandHandler;
    private UnknownCommandHandler unknownCommandHandler;
    private ScrapperClient scrapperClient;

    @BeforeEach
    void setUp() {
        scrapperClient = mock(ScrapperClient.class);
        startCommandHandler = new StartCommandHandler(scrapperClient);
        unknownCommandHandler = new UnknownCommandHandler();
        helpCommandHandler = new HelpCommandHandler(List.of(startCommandHandler));
    }

    @Test
    @DisplayName("POS: При получении /start бот отвечает приветственным сообщением")
    void shouldHandleStartCommand() {
        Update update = createUpdateExample("/start");
        doThrow(ChatAlreadyExistsException.class).when(scrapperClient).registerChat(12345L);

        BotResponse response = startCommandHandler.handle(update);

        System.out.println(response);
        assertTrue(response.text().contains("уже зарегистрированы"));
        verify(scrapperClient, times(1)).registerChat(12345L);
    }

    @Test
    @DisplayName("POS: При получении /help бот отвечает описанием команд")
    void shouldHandleHelpCommand() {
        Update update = createUpdateExample("/help");

        BotResponse response = helpCommandHandler.handle(update);

        String responseText = response.text();
        assertTrue(responseText.contains("Доступные команды:"));
        assertTrue(responseText.contains("/start"));
        assertTrue(responseText.contains("/help"));
    }

    @Test
    @DisplayName("NEG: При получении неизвестной команды бот отвечает сообщением об ошибке")
    void shouldHandleUnknownCommand() {
        Update update = createUpdateExample("/abracadabra");

        BotResponse response = unknownCommandHandler.handle(update);

        String responseText = response.text();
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
