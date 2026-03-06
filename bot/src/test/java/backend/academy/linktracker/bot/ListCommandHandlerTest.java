package backend.academy.linktracker.bot;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.bot.client.ScrapperClient;
import backend.academy.linktracker.bot.dto.BotResponse;
import backend.academy.linktracker.bot.exception.ChatNotExistException;
import backend.academy.linktracker.bot.exception.InvalidRequestParametersException;
import backend.academy.linktracker.bot.handler.ListCommandHandler;
import backend.academy.linktracker.bot.model.Link;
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
class ListCommandHandlerTest {

    @Mock
    private ScrapperClient client;

    @Mock
    private Update update;

    @Mock
    private Message message;

    @Mock
    private Chat chat;

    private ListCommandHandler handler;

    private final long CHAT_ID = 123L;

    @BeforeEach
    void setUp() {
        handler = new ListCommandHandler(client);

        lenient().when(update.message()).thenReturn(message);
        lenient().when(message.chat()).thenReturn(chat);
        lenient().when(chat.id()).thenReturn(CHAT_ID);
    }

    @Test
    void command_shouldReturnList() {
        assertThat(handler.command()).isEqualTo("list");
    }

    @Test
    void description_shouldReturnDescription() {
        assertThat(handler.description()).isNotEmpty();
    }

    @Test
    void handle_withoutTag_returnsAllLinks() {
        when(message.text()).thenReturn("/list");
        List<Link> links = List.of(
                new Link("https://github.com/user/repo1", List.of("java", "spring"), List.of()),
                new Link("https://github.com/user/repo2", List.of("python"), List.of("filter")));
        when(client.getLinks(CHAT_ID)).thenReturn(links);

        BotResponse response = handler.handle(update);

        String expected = """
            1. https://github.com/user/repo1
               tags: java, spring
            2. https://github.com/user/repo2
               tags: python
               filters: filter
            """;
        assertThat(response.text()).isEqualTo(expected);
        verify(client).getLinks(CHAT_ID);
    }

    @Test
    void handle_withTag_filtersLinks() {
        when(message.text()).thenReturn("/list java");
        List<Link> allLinks = List.of(
                new Link("https://github.com/user/repo1", List.of("java", "spring"), List.of()),
                new Link("https://github.com/user/repo2", List.of("python"), List.of()),
                new Link("https://github.com/user/repo3", List.of("java"), List.of()));
        when(client.getLinks(CHAT_ID)).thenReturn(allLinks);

        BotResponse response = handler.handle(update);

        String expected = """
            1. https://github.com/user/repo1
               tags: java, spring
            2. https://github.com/user/repo3
               tags: java
            """;
        assertThat(response.text()).isEqualTo(expected);
    }

    @Test
    void handle_whenNoLinks_returnsNoLinksMessage() {
        when(message.text()).thenReturn("/list");
        when(client.getLinks(CHAT_ID)).thenReturn(List.of());

        BotResponse response = handler.handle(update);

        assertThat(response.text()).isEqualTo("Ссылок нет.");
    }

    @Test
    void handle_whenNoLinksAfterFilter_returnsNoLinksMessage() {
        when(message.text()).thenReturn("/list rust");
        List<Link> allLinks = List.of(new Link("https://github.com/user/repo1", List.of("java"), List.of()));
        when(client.getLinks(CHAT_ID)).thenReturn(allLinks);

        BotResponse response = handler.handle(update);

        assertThat(response.text()).isEqualTo("Ссылок нет.");
    }

    @Test
    void handle_whenChatNotExist_returnsStartMessage() {
        when(message.text()).thenReturn("/list");
        when(client.getLinks(CHAT_ID)).thenThrow(new ChatNotExistException());

        BotResponse response = handler.handle(update);

        assertThat(response.text()).contains("/start");
    }

    @Test
    void handle_whenInvalidRequest_returnsInvalidTagMessage() {
        when(message.text()).thenReturn("/list java");
        when(client.getLinks(CHAT_ID)).thenThrow(new InvalidRequestParametersException());

        BotResponse response = handler.handle(update);

        assertThat(response.text()).isEqualTo("Некорректный тег.");
    }

    @Test
    void handle_whenOtherException_returnsUnavailableMessage() {
        when(message.text()).thenReturn("/list");
        when(client.getLinks(CHAT_ID)).thenThrow(new RuntimeException("service error"));

        BotResponse response = handler.handle(update);

        assertThat(response.text()).isEqualTo("Сервис временно недоступен.");
    }

    @Test
    void handle_withExtraSpaces_extractsTag() {
        when(message.text()).thenReturn("  /list   java   ");
        List<Link> allLinks = List.of(new Link("https://github.com/user/repo1", List.of("java"), List.of()));
        when(client.getLinks(CHAT_ID)).thenReturn(allLinks);

        BotResponse response = handler.handle(update);

        String expected = """
            1. https://github.com/user/repo1
               tags: java
            """;
        assertThat(response.text()).isEqualTo(expected);
    }
}
