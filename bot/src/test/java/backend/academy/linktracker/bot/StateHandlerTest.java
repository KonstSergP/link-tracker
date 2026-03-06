package backend.academy.linktracker.bot;

import static backend.academy.linktracker.bot.model.UserState.IDLE;
import static backend.academy.linktracker.bot.model.UserState.WAITING_FOR_TAGS;
import static backend.academy.linktracker.bot.model.UserState.WAITING_FOR_UNTRACK_URL;
import static backend.academy.linktracker.bot.model.UserState.WAITING_FOR_URL;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.bot.dto.BotResponse;
import backend.academy.linktracker.bot.handler.CommandHandler;
import backend.academy.linktracker.bot.handler.StateHandler;
import backend.academy.linktracker.bot.handler.TrackCommandHandler;
import backend.academy.linktracker.bot.handler.UnknownCommandHandler;
import backend.academy.linktracker.bot.handler.UntrackCommandHandler;
import backend.academy.linktracker.bot.model.Session;
import backend.academy.linktracker.bot.repository.SessionRepository;
import com.pengrad.telegrambot.model.Chat;
import com.pengrad.telegrambot.model.Message;
import com.pengrad.telegrambot.model.Update;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class StateHandlerTest {

    @Mock
    private SessionRepository sessions;

    @Mock
    private TrackCommandHandler trackHandler;

    @Mock
    private UntrackCommandHandler untrackHandler;

    @Mock
    private UnknownCommandHandler unknownCommandHandler;

    @Mock
    private CommandHandler helpHandler; // например, для /help

    @Mock
    private Update update;

    @Mock
    private Message message;

    @Mock
    private Chat chat;

    private StateHandler stateHandler;

    private final long CHAT_ID = 42L;

    @BeforeEach
    void setUp() {
        when(trackHandler.command()).thenReturn("track");
        when(untrackHandler.command()).thenReturn("untrack");
        when(helpHandler.command()).thenReturn("help");

        when(update.message()).thenReturn(message);
        when(message.chat()).thenReturn(chat);
        when(chat.id()).thenReturn(CHAT_ID);

        List<CommandHandler> handlers = List.of(trackHandler, untrackHandler, helpHandler);
        stateHandler = new StateHandler(sessions, trackHandler, untrackHandler, unknownCommandHandler, handlers);
    }

    @Test
    void shouldClearSessionIfExistsAndNotIdle_whenCommandReceived() {
        String command = "/track";
        Session session = new Session(WAITING_FOR_URL, null);
        when(message.text()).thenReturn(command);
        when(sessions.getSession(CHAT_ID)).thenReturn(session);
        when(trackHandler.handle(update)).thenReturn(new BotResponse("ok"));

        BotResponse response = stateHandler.handle(update);

        assertThat(response.text()).isEqualTo("ok");
        verify(sessions).clearSession(CHAT_ID);
        verify(trackHandler).handle(update);
        verify(untrackHandler, never()).handle(any());
        verify(helpHandler, never()).handle(any());
    }

    @Test
    void shouldCallCorrectCommandHandler_whenCommandExists() {
        String command = "/help";
        when(message.text()).thenReturn(command);
        when(helpHandler.handle(update)).thenReturn(new BotResponse("help message"));

        BotResponse response = stateHandler.handle(update);

        assertThat(response.text()).isEqualTo("help message");
        verify(helpHandler).handle(update);
        verify(unknownCommandHandler, never()).handle(any());
        verify(trackHandler, never()).handle(any());
    }

    @Test
    void shouldCallUnknownHandler_whenCommandNotRegistered() {
        String command = "/unknown";
        when(message.text()).thenReturn(command);
        when(unknownCommandHandler.handle(update)).thenReturn(new BotResponse("unknown"));

        BotResponse response = stateHandler.handle(update);

        assertThat(response.text()).isEqualTo("unknown");
        verify(unknownCommandHandler).handle(update);
        verify(trackHandler, never()).handle(any());
        verify(helpHandler, never()).handle(any());
    }

    @Test
    void shouldCallUnknownHandler_whenOnlySlash() {
        when(message.text()).thenReturn("/");
        when(unknownCommandHandler.handle(update)).thenReturn(new BotResponse("unknown"));

        BotResponse response = stateHandler.handle(update);

        assertThat(response.text()).isEqualTo("unknown");
        verify(unknownCommandHandler).handle(update);
    }

    @Test
    void shouldReturnHelpMessage_whenNoCommand() {
        String text = "just text";
        when(message.text()).thenReturn(text);
        when(sessions.getSession(CHAT_ID)).thenReturn(null);

        BotResponse response = stateHandler.handle(update);

        assertThat(response.text()).contains("/help");
    }

    @Test
    void shouldContinueTrackDialog_whenStateWaitingForUrl() {
        String text = "http://example.com";
        Session session = new Session(WAITING_FOR_URL, null);
        when(message.text()).thenReturn(text);
        when(sessions.getSession(CHAT_ID)).thenReturn(session);
        when(trackHandler.continueDialog(update)).thenReturn(new BotResponse("url processed"));

        BotResponse response = stateHandler.handle(update);

        assertThat(response.text()).isEqualTo("url processed");
        verify(trackHandler).continueDialog(update);
        verify(untrackHandler, never()).continueDialog(any());
        verify(trackHandler, never()).handle(any());
    }

    @Test
    void shouldContinueTrackDialog_whenStateWaitingForTags() {
        String text = "tag1 tag2";
        Session session = new Session(WAITING_FOR_TAGS, "http://example.com");
        when(message.text()).thenReturn(text);
        when(sessions.getSession(CHAT_ID)).thenReturn(session);
        when(trackHandler.continueDialog(update)).thenReturn(new BotResponse("tags processed"));

        BotResponse response = stateHandler.handle(update);

        assertThat(response.text()).isEqualTo("tags processed");
        verify(trackHandler).continueDialog(update);
    }

    @Test
    void shouldContinueUntrackDialog_whenStateWaitingForUntrackUrl() {
        String text = "http://example.com";
        Session session = new Session(WAITING_FOR_UNTRACK_URL, null);
        when(message.text()).thenReturn(text);
        when(sessions.getSession(CHAT_ID)).thenReturn(session);
        when(untrackHandler.continueDialog(update)).thenReturn(new BotResponse("untracked"));

        BotResponse response = stateHandler.handle(update);

        assertThat(response.text()).isEqualTo("untracked");
        verify(untrackHandler).continueDialog(update);
        verify(trackHandler, never()).continueDialog(any());
    }

    @Test
    void shouldTrimInputText() {
        String text = "  /track   ";
        when(message.text()).thenReturn(text);
        when(trackHandler.handle(update)).thenReturn(new BotResponse("ok"));

        BotResponse response = stateHandler.handle(update);

        assertThat(response.text()).isEqualTo("ok");
        verify(trackHandler).handle(update);
    }
}
