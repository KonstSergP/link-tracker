package backend.academy.linktracker.bot;

import static com.pengrad.telegrambot.UpdatesListener.CONFIRMED_UPDATES_ALL;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.bot.dto.BotResponse;
import backend.academy.linktracker.bot.handler.StateHandler;
import backend.academy.linktracker.bot.listener.BotUpdatesListener;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.model.Chat;
import com.pengrad.telegrambot.model.Message;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.SendMessage;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BotUpdatesListenerTest {

    @Mock
    private TelegramBot bot;

    @Mock
    private StateHandler stateHandler;

    @Mock
    private Update update;

    @Mock
    private Message message;

    @Mock
    private Chat chat;

    @Captor
    private ArgumentCaptor<SendMessage> sendMessageCaptor;

    private BotUpdatesListener listener;

    @BeforeEach
    void setUp() {
        listener = new BotUpdatesListener(bot, stateHandler);
    }

    @Test
    void shouldSkipUpdateWhenMessageIsNull() {
        when(update.message()).thenReturn(null);

        int result = listener.process(List.of(update));

        assertThat(result).isEqualTo(CONFIRMED_UPDATES_ALL);
        verify(stateHandler, never()).handle(any());
        verify(bot, never()).execute(any());
    }

    @Test
    void shouldSkipUpdateWhenMessageTextIsNull() {
        when(update.message()).thenReturn(message);
        when(message.text()).thenReturn(null);

        int result = listener.process(List.of(update));

        assertThat(result).isEqualTo(CONFIRMED_UPDATES_ALL);
        verify(stateHandler, never()).handle(any());
        verify(bot, never()).execute(any());
    }

    @Test
    void shouldProcessValidUpdate() {
        long chatId = 123L;
        String text = "/start";
        String responseText = "Hello";

        when(update.message()).thenReturn(message);
        when(message.text()).thenReturn(text);
        when(message.chat()).thenReturn(chat);
        when(chat.id()).thenReturn(chatId);
        when(stateHandler.handle(update)).thenReturn(new BotResponse(responseText));

        int result = listener.process(List.of(update));

        assertThat(result).isEqualTo(CONFIRMED_UPDATES_ALL);
        verify(stateHandler, times(1)).handle(update);
        verify(bot, times(1)).execute(sendMessageCaptor.capture());

        SendMessage sent = sendMessageCaptor.getValue();
        assertThat(sent.getChatId()).isEqualTo(chatId);
        assertThat(sent.getText()).isEqualTo(responseText);
    }

    @Test
    void shouldProcessMultipleUpdates() {
        Update update1 = mock(Update.class);
        Update update2 = mock(Update.class);
        Message message1 = mock(Message.class);
        Message message2 = mock(Message.class);
        Chat chat1 = mock(Chat.class);
        Chat chat2 = mock(Chat.class);

        when(update1.message()).thenReturn(message1);
        when(message1.text()).thenReturn("/start");
        when(message1.chat()).thenReturn(chat1);
        when(chat1.id()).thenReturn(1L);
        when(stateHandler.handle(update1)).thenReturn(new BotResponse("resp1"));

        when(update2.message()).thenReturn(message2);
        when(message2.text()).thenReturn("/help");
        when(message2.chat()).thenReturn(chat2);
        when(chat2.id()).thenReturn(2L);
        when(stateHandler.handle(update2)).thenReturn(new BotResponse("resp2"));

        int result = listener.process(List.of(update1, update2));

        assertThat(result).isEqualTo(CONFIRMED_UPDATES_ALL);
        verify(stateHandler, times(2)).handle(any());
        verify(bot, times(2)).execute(any());
    }
}
