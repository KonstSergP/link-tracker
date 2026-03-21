package backend.academy.linktracker.scrapper;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import backend.academy.linktracker.scrapper.controller.HttpChatController;
import backend.academy.linktracker.scrapper.controller.HttpLinksController;
import backend.academy.linktracker.scrapper.dto.AddLinkRequest;
import backend.academy.linktracker.scrapper.dto.LinkResponse;
import backend.academy.linktracker.scrapper.dto.RemoveLinkRequest;
import backend.academy.linktracker.scrapper.exception.ChatAlreadyExistsException;
import backend.academy.linktracker.scrapper.exception.ChatNotExistException;
import backend.academy.linktracker.scrapper.exception.LinkAlreadyExistsException;
import backend.academy.linktracker.scrapper.exception.LinkNotExistException;
import backend.academy.linktracker.scrapper.mapper.LinkMapper;
import backend.academy.linktracker.scrapper.model.Link;
import backend.academy.linktracker.scrapper.repository.ChatRepository;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import backend.academy.linktracker.scrapper.service.LinkService;
import backend.academy.linktracker.scrapper.service.TgChatService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = {HttpChatController.class, HttpLinksController.class})
class HttpControllersTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TgChatService tgChatService;

    @MockitoBean
    private LinkService linkService;

    @MockitoBean
    private LinkMapper linkMapper;

    private final ObjectMapper objectMapper = new ObjectMapper();
    
    private static final String TEST_URL = "https://github.com/user/repo";

    @Test
    void addChat_success() throws Exception {
        long chatId = 123L;

        mockMvc.perform(post("/tg-chat/{id}", chatId)).andExpect(status().isOk());

        verify(tgChatService).register(chatId);
    }

    @Test
    void addChat_conflict() throws Exception {
        long chatId = 123L;
        doThrow(new ChatAlreadyExistsException()).when(tgChatService).register(chatId);

        mockMvc.perform(post("/tg-chat/{id}", chatId))
               .andExpect(status().isConflict())
               .andExpect(jsonPath("$.code").value("409"))
               .andExpect(jsonPath("$.exceptionName").value(ChatAlreadyExistsException.class.getSimpleName()));
    }

    @Test
    void deleteChat_success() throws Exception {
        long chatId = 123L;

        mockMvc.perform(delete("/tg-chat/{id}", chatId)).andExpect(status().isOk());

        verify(tgChatService).unregister(chatId);
    }

    @Test
    void deleteChat_notFound() throws Exception {
        long chatId = 123L;
        doThrow(new ChatNotExistException()).when(tgChatService).unregister(chatId);

        mockMvc.perform(delete("/tg-chat/{id}", chatId))
               .andExpect(status().isNotFound())
               .andExpect(jsonPath("$.code").value("404"))
               .andExpect(jsonPath("$.exceptionName").value(ChatNotExistException.class.getSimpleName()));
    }

    @Test
    void getLinks_success() throws Exception {
        long chatId = 123L;
        List<Link> links = List.of(new Link("url1", List.of("tag1"), List.of()));
        List<LinkResponse> responses = List.of(new LinkResponse(chatId, "url1", List.of("tag1"), List.of()));

        when(linkService.getLinks(chatId, 100, 0)).thenReturn(links);
        when(linkMapper.toLinkResponse(eq(chatId), any(Link.class))).thenReturn(responses.getFirst());

        mockMvc.perform(get("/links").header("Tg-Chat-Id", chatId))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.size").value(1))
               .andExpect(jsonPath("$.links[0].url").value("url1"));

        verify(linkService).getLinks(chatId, 100, 0);
    }

    @Test
    void getLinks_chatNotFound() throws Exception {
        long chatId = 123L;
        when(linkService.getLinks(chatId, 100, 0)).thenThrow(new ChatNotExistException());

        mockMvc.perform(get("/links").header("Tg-Chat-Id", chatId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.exceptionName").value(ChatNotExistException.class.getSimpleName()));
    }

    @Test
    void addLink_success() throws Exception {
        long chatId = 123L;
        AddLinkRequest request = new AddLinkRequest(TEST_URL, List.of("java"), List.of());
        Link link = new Link(TEST_URL, List.of("java"), List.of());
        LinkResponse response = new LinkResponse(chatId, TEST_URL, List.of("java"), List.of());

        when(linkService.addLink(chatId, link)).thenReturn(link);
        when(linkMapper.fromAddLinkRequest(request)).thenReturn(link);
        when(linkMapper.toLinkResponse(chatId, link)).thenReturn(response);

        mockMvc.perform(post("/links")
                        .header("Tg-Chat-Id", chatId)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value(TEST_URL))
                .andExpect(jsonPath("$.tags[0]").value("java"));
    }

    @Test
    void addLink_chatNotFound() throws Exception {
        long chatId = 123L;
        AddLinkRequest request = new AddLinkRequest(TEST_URL, List.of(), List.of());
        Link link = new Link(TEST_URL, List.of(), List.of());

        when(linkMapper.fromAddLinkRequest(any())).thenReturn(link);
        when(linkService.addLink(eq(chatId), any(Link.class))).thenThrow(new ChatNotExistException());

        mockMvc.perform(post("/links")
                       .header("Tg-Chat-Id", chatId)
                       .contentType(APPLICATION_JSON)
                       .content(objectMapper.writeValueAsString(request)))
               .andExpect(status().isNotFound())
               .andExpect(jsonPath("$.exceptionName").value(ChatNotExistException.class.getSimpleName()));
    }

    @Test
    void addLink_linkAlreadyExists() throws Exception {
        long chatId = 123L;
        Link link = new Link(TEST_URL, List.of("java"), List.of());
        AddLinkRequest request = new AddLinkRequest(TEST_URL, List.of(), List.of());
        when(linkMapper.fromAddLinkRequest(any())).thenReturn(link);
        when(linkService.addLink(eq(chatId), eq(link))).thenThrow(new LinkAlreadyExistsException());

        mockMvc.perform(post("/links")
                        .header("Tg-Chat-Id", chatId)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.exceptionName").value(LinkAlreadyExistsException.class.getSimpleName()));
    }

    @Test
    void addLink_invalidBody() throws Exception {
        long chatId = 123L;
        String invalidJson = "{\"link\": \"\", \"tags\": []}";

        mockMvc.perform(post("/links")
                        .header("Tg-Chat-Id", chatId)
                        .contentType(APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("400"))
                .andExpect(jsonPath("$.exceptionName").value("MethodArgumentNotValidException"));
    }

    @Test
    void deleteLink_success() throws Exception {
        long chatId = 123L;
        RemoveLinkRequest request = new RemoveLinkRequest(TEST_URL);
        Link link = new Link(TEST_URL, List.of("java"), List.of());
        LinkResponse response = new LinkResponse(chatId, TEST_URL, List.of("java"), List.of());

        when(linkService.removeLink(chatId, request.link())).thenReturn(link);
        when(linkMapper.toLinkResponse(chatId, link)).thenReturn(response);

        mockMvc.perform(delete("/links")
                        .header("Tg-Chat-Id", chatId)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value(TEST_URL));
    }

    @Test
    void deleteLink_chatNotFound() throws Exception {
        long chatId = 123L;
        RemoveLinkRequest request = new RemoveLinkRequest(TEST_URL);
        when(linkService.removeLink(chatId, TEST_URL)).thenThrow(new ChatNotExistException());

        mockMvc.perform(delete("/links")
                        .header("Tg-Chat-Id", chatId)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.exceptionName").value(ChatNotExistException.class.getSimpleName()));
    }

    @Test
    void deleteLink_linkNotFound() throws Exception {
        long chatId = 123L;
        RemoveLinkRequest request = new RemoveLinkRequest(TEST_URL);
        when(linkService.removeLink(chatId, TEST_URL)).thenThrow(new LinkNotExistException());

        mockMvc.perform(delete("/links")
                        .header("Tg-Chat-Id", chatId)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.exceptionName").value(LinkNotExistException.class.getSimpleName()));
    }

    @Test
    void deleteLink_invalidBody() throws Exception {
        long chatId = 123L;
        String invalidJson = "{\"link\": \"\"}";

        mockMvc.perform(delete("/links")
                        .header("Tg-Chat-Id", chatId)
                        .contentType(APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("400"))
                .andExpect(jsonPath("$.exceptionName").value("MethodArgumentNotValidException"));
    }
}
