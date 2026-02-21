package backend.academy.linktracker.bot;

import static com.pengrad.telegrambot.UpdatesListener.CONFIRMED_UPDATES_ALL;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.bot.command.CommandHandler;
import backend.academy.linktracker.bot.command.UnknownCommandHandler;
import backend.academy.linktracker.bot.listener.BotUpdatesListener;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.SendMessage;
import com.pengrad.telegrambot.utility.BotUtils;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

public class BotUpdatesListenerTest {

    private TelegramBot telegramBotMock;
    private CommandHandler commandHandlerMock;
    private UnknownCommandHandler unknownCommandHandlerMock;
    private BotUpdatesListener botUpdatesListener;

    @BeforeEach
    void setUp() {
        telegramBotMock = mock(TelegramBot.class);
        commandHandlerMock = mock(CommandHandler.class);
        unknownCommandHandlerMock = mock(UnknownCommandHandler.class);

        when(commandHandlerMock.command()).thenReturn("/test");

        botUpdatesListener =
                new BotUpdatesListener(telegramBotMock, List.of(commandHandlerMock), unknownCommandHandlerMock);
    }

    @Test
    @DisplayName("POS: Если команда известна, вызывается соответствующий CommandHandler")
    void shouldProcessKnownCommand() {
        Update update = createUpdateExample("/test");
        SendMessage expectedResponse = new SendMessage(12345L, "Test Handled");
        when(commandHandlerMock.handle(any(Update.class))).thenReturn(expectedResponse);

        int result = botUpdatesListener.process(List.of(update));

        assertEquals(CONFIRMED_UPDATES_ALL, result);
        verify(commandHandlerMock, times(1)).handle(any(Update.class));
        verify(unknownCommandHandlerMock, never()).handle(any());
        verify(telegramBotMock, times(1)).execute(expectedResponse);
    }

    @Test
    @DisplayName("NEG: Если команда неизвестна, вызывается UnknownCommandHandler")
    void shouldProcessUnknownCommand() {
        Update update = createUpdateExample("/abracadabra");
        SendMessage expectedResponse = new SendMessage(12345L, "Unknown Command");
        when(unknownCommandHandlerMock.handle(any(Update.class))).thenReturn(expectedResponse);

        int result = botUpdatesListener.process(List.of(update));

        assertEquals(CONFIRMED_UPDATES_ALL, result);
        verify(commandHandlerMock, never()).handle(any());
        verify(unknownCommandHandlerMock, times(1)).handle(any(Update.class));
        verify(telegramBotMock, times(1)).execute(expectedResponse);
    }

    @Test
    @DisplayName("NEG: Игнорируются апдейты без текста")
    void shouldIgnoreUpdateWithoutText() {
        String jsonWithoutText = """
            {
              "message": {
                "chat": {
                  "id": 12345
                }
              }
            }
            """;
        Update update = BotUtils.parseUpdate(jsonWithoutText);

        int result = botUpdatesListener.process(List.of(update));

        assertEquals(CONFIRMED_UPDATES_ALL, result);
        verify(commandHandlerMock, never()).handle(any());
        verify(unknownCommandHandlerMock, never()).handle(any());
        verify(telegramBotMock, never()).execute(any());
    }

    @Test
    @DisplayName("POS: Корректно обрабатывается список из нескольких апдейтов")
    void shouldProcessMultipleUpdates() {
        Update knownUpdate = createUpdateExample("/test");
        Update unknownUpdate = createUpdateExample("/blabla");
        Update emptyUpdate = BotUtils.parseUpdate("{\"message\": {\"chat\": {\"id\": 12345}}}");

        SendMessage knownResponse = new SendMessage(12345L, "Known");
        SendMessage unknownResponse = new SendMessage(12345L, "Unknown");
        when(commandHandlerMock.handle(knownUpdate)).thenReturn(knownResponse);
        when(unknownCommandHandlerMock.handle(unknownUpdate)).thenReturn(unknownResponse);

        int result = botUpdatesListener.process(List.of(knownUpdate, emptyUpdate, unknownUpdate));

        assertEquals(CONFIRMED_UPDATES_ALL, result);
        verify(commandHandlerMock, times(1)).handle(any());
        verify(unknownCommandHandlerMock, times(1)).handle(any());
        verify(telegramBotMock, times(1)).execute(knownResponse);
        verify(telegramBotMock, times(1)).execute(unknownResponse);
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
