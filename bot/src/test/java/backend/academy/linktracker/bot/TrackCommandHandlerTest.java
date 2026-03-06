package backend.academy.linktracker.bot;

import static backend.academy.linktracker.bot.model.UserState.WAITING_FOR_TAGS;
import static backend.academy.linktracker.bot.model.UserState.WAITING_FOR_URL;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.bot.client.ScrapperClient;
import backend.academy.linktracker.bot.dto.BotResponse;
import backend.academy.linktracker.bot.exception.ChatNotExistException;
import backend.academy.linktracker.bot.exception.InvalidRequestParametersException;
import backend.academy.linktracker.bot.exception.LinkAlreadyExistsException;
import backend.academy.linktracker.bot.handler.TrackCommandHandler;
import backend.academy.linktracker.bot.model.Link;
import backend.academy.linktracker.bot.model.Session;
import backend.academy.linktracker.bot.model.UserState;
import backend.academy.linktracker.bot.repository.SessionRepository;
import backend.academy.linktracker.bot.validation.LinkValidationService;
import com.pengrad.telegrambot.model.Chat;
import com.pengrad.telegrambot.model.Message;
import com.pengrad.telegrambot.model.Update;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TrackCommandHandlerTest {

    @Mock
    private SessionRepository sessions;

    @Mock
    private ScrapperClient client;

    @Mock
    private LinkValidationService validator;

    @Mock
    private Update update;

    @Mock
    private Message message;

    @Mock
    private Chat chat;

    @Captor
    private ArgumentCaptor<Session> sessionCaptor;

    @Captor
    private ArgumentCaptor<Link> linkCaptor;

    private TrackCommandHandler handler;

    private final long CHAT_ID = 123L;

    @BeforeEach
    void setUp() {
        handler = new TrackCommandHandler(sessions, client, validator);

        lenient().when(update.message()).thenReturn(message);
        lenient().when(message.chat()).thenReturn(chat);
        lenient().when(chat.id()).thenReturn(CHAT_ID);
    }

    @Test
    void command_shouldReturnTrack() {
        assertThat(handler.command()).isEqualTo("track");
    }

    @Test
    void description_shouldReturnDescription() {
        assertThat(handler.description()).isNotEmpty();
    }

    @Test
    void handle_whenChatNotExist_returnsStartMessage() {
        when(client.getLinks(CHAT_ID)).thenThrow(new ChatNotExistException());

        BotResponse response = handler.handle(update);

        assertThat(response.text()).contains("/start");
        verify(sessions, never()).setSession(anyLong(), any());
    }

    @Test
    void handle_whenOtherException_returnsUnavailableMessage() {
        when(client.getLinks(CHAT_ID)).thenThrow(new RuntimeException("Service error"));

        BotResponse response = handler.handle(update);

        assertThat(response.text()).contains("недоступен.");
        verify(sessions, never()).setSession(anyLong(), any());
    }

    @Test
    void handle_success_setsSessionAndReturnsPrompt() {
        when(client.getLinks(CHAT_ID)).thenReturn(List.of());

        handler.handle(update);

        verify(sessions).setSession(eq(CHAT_ID), sessionCaptor.capture());
        Session captured = sessionCaptor.getValue();
        assertThat(captured.getState()).isEqualTo(WAITING_FOR_URL);
        assertThat(captured.getUrl()).isNull();
    }

    @Test
    void continueDialog_waitingForUrl_callsHandleUrl() {
        Session session = new Session(WAITING_FOR_URL, null);
        when(sessions.getSession(CHAT_ID)).thenReturn(session);
        when(message.text()).thenReturn("https://github.com/user/repo");
        when(validator.isValid("https://github.com/user/repo")).thenReturn(true);

        handler.continueDialog(update);

        verify(sessions).setSession(eq(CHAT_ID), sessionCaptor.capture());
        Session updated = sessionCaptor.getValue();
        assertThat(updated.getState()).isEqualTo(WAITING_FOR_TAGS);
        assertThat(updated.getUrl()).isEqualTo("https://github.com/user/repo");
    }

    @Test
    void continueDialog_waitingForUrl_invalidUrl_NotGoingForward() {
        Session session = new Session(WAITING_FOR_URL, null);
        when(sessions.getSession(CHAT_ID)).thenReturn(session);
        when(message.text()).thenReturn("invalid-url");
        when(validator.isValid("invalid-url")).thenReturn(false);

        handler.continueDialog(update);

        verify(sessions, never()).setSession(anyLong(), any());
    }

    @Test
    void continueDialog_waitingForTags_noTags_success() {
        Session session = new Session(WAITING_FOR_TAGS, "https://github.com/user/repo");
        when(sessions.getSession(CHAT_ID)).thenReturn(session);
        when(message.text()).thenReturn("   ");
        doNothing().when(client).addLink(eq(CHAT_ID), any(Link.class));

        handler.continueDialog(update);

        verify(client).addLink(eq(CHAT_ID), linkCaptor.capture());
        Link link = linkCaptor.getValue();
        assertThat(link.url()).isEqualTo("https://github.com/user/repo");
        assertThat(link.tags()).isEmpty();
        verify(sessions).clearSession(CHAT_ID);
    }

    @Test
    void continueDialog_waitingForTags_withTags_success() {
        Session session = new Session(WAITING_FOR_TAGS, "https://github.com/user/repo");
        when(sessions.getSession(CHAT_ID)).thenReturn(session);
        when(message.text()).thenReturn("java, spring,   , maven");
        doNothing().when(client).addLink(eq(CHAT_ID), any(Link.class));

        handler.continueDialog(update);

        verify(client).addLink(eq(CHAT_ID), linkCaptor.capture());
        Link link = linkCaptor.getValue();
        assertThat(link.tags()).containsExactly("java", "spring", "maven");
        verify(sessions).clearSession(CHAT_ID);
    }

    @Test
    void continueDialog_waitingForTags_chatNotExist() {
        Session session = new Session(WAITING_FOR_TAGS, "url");
        when(sessions.getSession(CHAT_ID)).thenReturn(session);
        when(message.text()).thenReturn("tags");
        doThrow(new ChatNotExistException()).when(client).addLink(eq(CHAT_ID), any());

        BotResponse response = handler.continueDialog(update);

        assertThat(response.text()).contains("/start");
        verify(sessions, never()).clearSession(anyLong());
    }

    @Test
    void continueDialog_waitingForTags_linkAlreadyExists() {
        Session session = new Session(WAITING_FOR_TAGS, "url");
        when(sessions.getSession(CHAT_ID)).thenReturn(session);
        when(message.text()).thenReturn("tags");
        doThrow(new LinkAlreadyExistsException()).when(client).addLink(eq(CHAT_ID), any());

        handler.continueDialog(update);

        verify(sessions, never()).clearSession(anyLong());
    }

    @Test
    void continueDialog_waitingForTags_invalidRequest() {
        Session session = new Session(WAITING_FOR_TAGS, "url");
        when(sessions.getSession(CHAT_ID)).thenReturn(session);
        when(message.text()).thenReturn("tags");
        doThrow(new InvalidRequestParametersException()).when(client).addLink(eq(CHAT_ID), any());

        handler.continueDialog(update);

        verify(sessions, never()).clearSession(anyLong());
    }

    @Test
    void continueDialog_waitingForTags_otherException() {
        Session session = new Session(WAITING_FOR_TAGS, "url");
        when(sessions.getSession(CHAT_ID)).thenReturn(session);
        when(message.text()).thenReturn("tags");
        doThrow(new RuntimeException("service error")).when(client).addLink(eq(CHAT_ID), any());

        handler.continueDialog(update);

        verify(sessions, never()).clearSession(anyLong());
    }

    @Test
    void continueDialog_unexpectedState_clearsSessionAndReturnsError() {
        Session session = new Session(UserState.IDLE, null);
        when(sessions.getSession(CHAT_ID)).thenReturn(session);
        when(message.text()).thenReturn("some text");

        BotResponse response = handler.continueDialog(update);

        assertThat(response.text()).isEqualTo("Произошла ошибка состояния. Попробуйте начать заново.");
        verify(sessions).clearSession(CHAT_ID);
        verify(client, never()).addLink(anyLong(), any());
    }
}
