package backend.academy.linktracker.scrapper;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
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
    private ChatRepository chatRepository;

    @MockitoBean
    private LinkRepository linksRepository;

    @MockitoBean
    private LinkMapper linkMapper;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void addChat_success() throws Exception {
        long chatId = 123L;
        when(chatRepository.isChatRegistered(chatId)).thenReturn(false);

        mockMvc.perform(post("/tg-chat/{id}", chatId)).andExpect(status().isOk());

        verify(chatRepository).registerChat(chatId);
    }

    @Test
    void addChat_conflict() throws Exception {
        long chatId = 123L;
        when(chatRepository.isChatRegistered(chatId)).thenReturn(true);

        mockMvc.perform(post("/tg-chat/{id}", chatId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("409"))
                .andExpect(jsonPath("$.exceptionName").value(ChatAlreadyExistsException.class.getSimpleName()));

        verify(chatRepository, never()).registerChat(anyLong());
    }

    @Test
    void deleteChat_success() throws Exception {
        long chatId = 123L;
        when(chatRepository.isChatRegistered(chatId)).thenReturn(true);

        mockMvc.perform(delete("/tg-chat/{id}", chatId)).andExpect(status().isOk());

        verify(linksRepository).removeById(chatId);
        verify(chatRepository).removeChat(chatId);
    }

    @Test
    void deleteChat_notFound() throws Exception {
        long chatId = 123L;
        when(chatRepository.isChatRegistered(chatId)).thenReturn(false);

        mockMvc.perform(delete("/tg-chat/{id}", chatId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("404"))
                .andExpect(jsonPath("$.exceptionName").value(ChatNotExistException.class.getSimpleName()));

        verify(linksRepository, never()).removeById(anyLong());
        verify(chatRepository, never()).removeChat(anyLong());
    }

    @Test
    void getLinks_success() throws Exception {
        long chatId = 123L;
        List<Link> links =
                List.of(new Link("url1", List.of("tag1"), List.of("filter1")), new Link("url2", List.of(), List.of()));
        List<LinkResponse> responses = List.of(
                new LinkResponse(chatId, "url1", List.of("tag1"), List.of("filter1")),
                new LinkResponse(chatId, "url2", List.of(), List.of()));

        when(chatRepository.isChatRegistered(chatId)).thenReturn(true);
        when(linksRepository.getLinksByChatId(chatId)).thenReturn(links);
        when(linkMapper.toLinkResponse(eq(chatId), any(Link.class))).thenReturn(responses.get(0), responses.get(1));

        mockMvc.perform(get("/links").header("Tg-Chat-Id", chatId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.links[0].url").value("url1"))
                .andExpect(jsonPath("$.links[1].url").value("url2"));

        verify(linksRepository).getLinksByChatId(chatId);
    }

    @Test
    void getLinks_chatNotFound() throws Exception {
        long chatId = 123L;
        when(chatRepository.isChatRegistered(chatId)).thenReturn(false);

        mockMvc.perform(get("/links").header("Tg-Chat-Id", chatId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.exceptionName").value(ChatNotExistException.class.getSimpleName()));

        verify(linksRepository, never()).getLinksByChatId(anyLong());
    }

    @Test
    void addLink_success() throws Exception {
        long chatId = 123L;
        AddLinkRequest request = new AddLinkRequest("https://github.com/user/repo", List.of("java"), List.of());
        Link link = new Link("https://github.com/user/repo", List.of("java"), List.of());
        LinkResponse response = new LinkResponse(chatId, "https://github.com/user/repo", List.of("java"), List.of());

        when(chatRepository.isChatRegistered(chatId)).thenReturn(true);
        when(linksRepository.existsByIdAndUrl(chatId, request.link())).thenReturn(false);
        when(linkMapper.fromAddLinkRequest(request)).thenReturn(link);
        when(linkMapper.toLinkResponse(chatId, link)).thenReturn(response);

        mockMvc.perform(post("/links")
                        .header("Tg-Chat-Id", chatId)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value("https://github.com/user/repo"))
                .andExpect(jsonPath("$.tags[0]").value("java"));

        verify(linksRepository).addLink(chatId, link);
    }

    @Test
    void addLink_chatNotFound() throws Exception {
        long chatId = 123L;
        AddLinkRequest request = new AddLinkRequest("https://github.com/user/repo", List.of(), List.of());
        when(chatRepository.isChatRegistered(chatId)).thenReturn(false);

        mockMvc.perform(post("/links")
                        .header("Tg-Chat-Id", chatId)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.exceptionName").value(ChatNotExistException.class.getSimpleName()));

        verify(linksRepository, never()).existsByIdAndUrl(anyLong(), anyString());
        verify(linksRepository, never()).addLink(anyLong(), any());
    }

    @Test
    void addLink_linkAlreadyExists() throws Exception {
        long chatId = 123L;
        AddLinkRequest request = new AddLinkRequest("https://github.com/user/repo", List.of(), List.of());
        when(chatRepository.isChatRegistered(chatId)).thenReturn(true);
        when(linksRepository.existsByIdAndUrl(chatId, request.link())).thenReturn(true);

        mockMvc.perform(post("/links")
                        .header("Tg-Chat-Id", chatId)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.exceptionName").value(LinkAlreadyExistsException.class.getSimpleName()));

        verify(linksRepository, never()).addLink(anyLong(), any());
    }

    @Test
    void addLink_invalidBody() throws Exception {
        long chatId = 123L;
        String invalidJson = "{\"link\": \"\", \"tags\": []}";
        when(chatRepository.isChatRegistered(chatId)).thenReturn(true);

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
        RemoveLinkRequest request = new RemoveLinkRequest("https://github.com/user/repo");
        Link link = new Link("https://github.com/user/repo", List.of("java"), List.of());
        LinkResponse response = new LinkResponse(chatId, "https://github.com/user/repo", List.of("java"), List.of());

        when(chatRepository.isChatRegistered(chatId)).thenReturn(true);
        when(linksRepository.removeByIdAndUrl(chatId, request.link())).thenReturn(Optional.of(link));
        when(linkMapper.toLinkResponse(chatId, link)).thenReturn(response);

        mockMvc.perform(delete("/links")
                        .header("Tg-Chat-Id", chatId)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value("https://github.com/user/repo"));
    }

    @Test
    void deleteLink_chatNotFound() throws Exception {
        long chatId = 123L;
        RemoveLinkRequest request = new RemoveLinkRequest("https://github.com/user/repo");
        when(chatRepository.isChatRegistered(chatId)).thenReturn(false);

        mockMvc.perform(delete("/links")
                        .header("Tg-Chat-Id", chatId)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.exceptionName").value(ChatNotExistException.class.getSimpleName()));

        verify(linksRepository, never()).removeByIdAndUrl(anyLong(), anyString());
    }

    @Test
    void deleteLink_linkNotFound() throws Exception {
        long chatId = 123L;
        RemoveLinkRequest request = new RemoveLinkRequest("https://github.com/user/repo");
        when(chatRepository.isChatRegistered(chatId)).thenReturn(true);
        when(linksRepository.removeByIdAndUrl(chatId, request.link())).thenReturn(Optional.empty());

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
        when(chatRepository.isChatRegistered(chatId)).thenReturn(true);

        mockMvc.perform(delete("/links")
                        .header("Tg-Chat-Id", chatId)
                        .contentType(APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("400"))
                .andExpect(jsonPath("$.exceptionName").value("MethodArgumentNotValidException"));
    }
}
