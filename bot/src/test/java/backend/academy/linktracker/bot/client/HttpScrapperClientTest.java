package backend.academy.linktracker.bot.client;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.delete;
import static com.github.tomakehurst.wiremock.client.WireMock.deleteRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.NOT_FOUND;

import backend.academy.linktracker.bot.client.http.HttpScrapperClient;
import backend.academy.linktracker.bot.dto.link.AddLinkRequest;
import backend.academy.linktracker.bot.dto.link.LinkResponse;
import backend.academy.linktracker.bot.exception.ChatAlreadyExistsException;
import backend.academy.linktracker.bot.exception.ChatNotExistException;
import backend.academy.linktracker.bot.exception.InvalidRequestParametersException;
import backend.academy.linktracker.bot.exception.LinkAlreadyExistsException;
import backend.academy.linktracker.bot.exception.LinkNotExistException;
import backend.academy.linktracker.bot.mapper.LinkMapper;
import backend.academy.linktracker.bot.model.Link;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.web.client.RestClient;
import org.wiremock.spring.EnableWireMock;

@EnableWireMock
class HttpScrapperClientTest {

    @RegisterExtension
    static WireMockExtension wireMock = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    private HttpScrapperClient client;
    private LinkMapper linkMapper;

    @BeforeEach
    void setUp() {
        RestClient restClient = RestClient.builder().baseUrl(wireMock.baseUrl()).build();
        linkMapper = mock(LinkMapper.class);
        client = new HttpScrapperClient(restClient, linkMapper);
    }

    @Test
    void registerChat_shouldSendPostRequest() {
        long chatId = 123L;
        wireMock.stubFor(
                post(urlEqualTo("/tg-chat/" + chatId)).willReturn(aResponse().withStatus(200)));

        client.registerChat(chatId);

        wireMock.verify(postRequestedFor(urlEqualTo("/tg-chat/" + chatId)));
    }

    @Test
    void registerChat_whenConflictWithChat_shouldThrow() {
        wireMock.stubFor(post(urlEqualTo("/tg-chat/" + 123L))
                .willReturn(aResponse()
                        .withStatus(CONFLICT.value())
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                            {
                                "description": "Chat already exists",
                                "code": "409",
                                "exceptionName": "ChatAlreadyExistsException",
                                "exceptionMessage": "message",
                                "stacktrace": []
                            }
                            """)));

        assertThatThrownBy(() -> client.registerChat(123L)).isInstanceOf(ChatAlreadyExistsException.class);
    }

    @Test
    void registerChat_whenConflictWithLink_shouldThrow() {
        long chatId = 123L;
        wireMock.stubFor(post(urlEqualTo("/tg-chat/" + chatId))
                .willReturn(aResponse()
                        .withStatus(CONFLICT.value())
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                            {
                                "description": "Link already exists",
                                "code": "409",
                                "exceptionName": "LinkAlreadyExistsException",
                                "exceptionMessage": "message",
                                "stacktrace": []
                            }
                            """)));

        assertThatThrownBy(() -> client.registerChat(chatId)).isInstanceOf(LinkAlreadyExistsException.class);
    }

    @Test
    void removeChat_shouldSendDeleteRequest() {
        long chatId = 123L;
        wireMock.stubFor(
                delete(urlEqualTo("/tg-chat/" + chatId)).willReturn(aResponse().withStatus(200)));

        client.removeChat(chatId);

        wireMock.verify(deleteRequestedFor(urlEqualTo("/tg-chat/" + chatId)));
    }

    @Test
    void removeChat_whenChatNotFound_shouldThrow() {
        long chatId = 123L;
        wireMock.stubFor(delete(urlEqualTo("/tg-chat/" + chatId))
                .willReturn(aResponse()
                        .withStatus(NOT_FOUND.value())
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                            {
                                "exceptionName": "ChatNotExistException"
                            }
                            """)));

        assertThatThrownBy(() -> client.removeChat(chatId)).isInstanceOf(ChatNotExistException.class);
    }

    @Test
    void getLinks_shouldSendGetRequestWithHeaderAndReturnMappedLinks() {
        long chatId = 123L;
        wireMock.stubFor(get(urlEqualTo("/links"))
                .withHeader("Tg-Chat-Id", equalTo(String.valueOf(chatId)))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                            {
                                "links": [
                                    {"id": 1, "url": "https://github.com/user/repo", "tags": ["tag1"]},
                                    {"id": 2, "url": "https://stackoverflow.com/questions/12345", "tags": []}
                                ],
                                "size": 2
                            }
                            """)));

        Link link1 = new Link("https://github.com/user/repo", List.of("tag1"), List.of());
        Link link2 = new Link("https://stackoverflow.com/questions/12345", List.of(), List.of());
        when(linkMapper.fromLinkResponse(any(LinkResponse.class))).thenReturn(link1, link2);

        List<Link> links = client.getLinks(chatId);

        assertThat(links).containsExactly(link1, link2);
        verify(linkMapper, times(2)).fromLinkResponse(any(LinkResponse.class));
    }

    @Test
    void getLinks_whenNotFoundWithChat_shouldThrow() {
        long chatId = 123L;
        wireMock.stubFor(get(urlEqualTo("/links"))
                .withHeader("Tg-Chat-Id", equalTo(String.valueOf(chatId)))
                .willReturn(aResponse()
                        .withStatus(NOT_FOUND.value())
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                            {
                                "exceptionName": "ChatNotExistException"
                            }
                            """)));

        assertThatThrownBy(() -> client.getLinks(chatId)).isInstanceOf(ChatNotExistException.class);
    }

    @Test
    void getLinks_whenBadRequest_shouldThrowInvalidRequestParametersException() {
        long chatId = 123L;
        wireMock.stubFor(get(urlEqualTo("/links"))
                .withHeader("Tg-Chat-Id", equalTo(String.valueOf(chatId)))
                .willReturn(aResponse()
                        .withStatus(BAD_REQUEST.value())
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                            {
                                "exceptionName": "InvalidRequestParametersException"
                            }
                            """)));

        assertThatThrownBy(() -> client.getLinks(chatId)).isInstanceOf(InvalidRequestParametersException.class);
    }

    @Test
    void addLink_shouldSendPostRequestWithHeaderAndBody() {
        long chatId = 123L;
        Link link = new Link("https://github.com/user/repo", List.of("tag1", "tag2"), List.of());
        var addRequest = new AddLinkRequest("https://github.com/user/repo", List.of("tag1", "tag2"), List.of());
        when(linkMapper.toAddLinkRequest(link)).thenReturn(addRequest);

        wireMock.stubFor(post(urlEqualTo("/links"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                            {
                                "id": 1,
                                "url": "https://github.com/user/repo",
                                "tags": ["tag1", "tag2"]
                            }
                            """)));

        client.addLink(chatId, link);

        wireMock.verify(
                postRequestedFor(urlEqualTo("/links")).withHeader("Tg-Chat-Id", equalTo(String.valueOf(chatId))));
    }

    @Test
    void addLink_whenConflictWithLink_shouldThrow() {
        long chatId = 123L;
        Link link = new Link("url", List.of(), List.of());
        when(linkMapper.toAddLinkRequest(link)).thenReturn(new AddLinkRequest("url", List.of(), List.of()));

        wireMock.stubFor(post(urlEqualTo("/links"))
                .willReturn(aResponse()
                        .withStatus(CONFLICT.value())
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                            {
                                "exceptionName": "LinkAlreadyExistsException"
                            }
                            """)));

        assertThatThrownBy(() -> client.addLink(chatId, link)).isInstanceOf(LinkAlreadyExistsException.class);
    }

    @Test
    void addLink_whenBadRequest_shouldThrow() {
        long chatId = 123L;
        Link link = new Link("url", List.of(), List.of());
        when(linkMapper.toAddLinkRequest(link)).thenReturn(new AddLinkRequest("url", List.of(), List.of()));

        wireMock.stubFor(post(urlEqualTo("/links"))
                .willReturn(aResponse()
                        .withStatus(BAD_REQUEST.value())
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                            {
                                "exceptionName": "InvalidRequestParametersException"
                            }
                            """)));

        assertThatThrownBy(() -> client.addLink(chatId, link)).isInstanceOf(InvalidRequestParametersException.class);
    }

    @Test
    void removeLink_shouldSendDeleteRequest() {
        long chatId = 123L;
        String url = "https://github.com/user/repo";

        wireMock.stubFor(delete(urlEqualTo("/links"))
                .withHeader("Tg-Chat-Id", equalTo(String.valueOf(chatId)))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                            {
                                "id": 1,
                                "url": "https://github.com/user/repo",
                                "tags": []
                            }
                            """)));

        client.removeLink(chatId, url);

        wireMock.verify(
                deleteRequestedFor(urlEqualTo("/links")).withHeader("Tg-Chat-Id", equalTo(String.valueOf(chatId))));
    }

    @Test
    void removeLink_whenNotFoundWithLink_shouldThrow() {
        long chatId = 123L;
        String url = "url";

        wireMock.stubFor(delete(urlEqualTo("/links"))
                .willReturn(aResponse()
                        .withStatus(NOT_FOUND.value())
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                            {
                                "exceptionName": "LinkNotExistException"
                            }
                            """)));

        assertThatThrownBy(() -> client.removeLink(chatId, url)).isInstanceOf(LinkNotExistException.class);
    }

    @Test
    void removeLink_whenNotFoundWithChat_shouldThrow() {
        long chatId = 123L;
        String url = "url";

        wireMock.stubFor(delete(urlEqualTo("/links"))
                .willReturn(aResponse()
                        .withStatus(NOT_FOUND.value())
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                            {
                                "exceptionName": "ChatNotExistException"
                            }
                            """)));

        assertThatThrownBy(() -> client.removeLink(chatId, url)).isInstanceOf(ChatNotExistException.class);
    }

    @Test
    void removeLink_whenBadRequest_shouldThrow() {
        long chatId = 123L;
        String url = "url";

        wireMock.stubFor(delete(urlEqualTo("/links"))
                .willReturn(aResponse()
                        .withStatus(BAD_REQUEST.value())
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                            {
                                "exceptionName": "InvalidRequestParametersException"
                            }
                            """)));

        assertThatThrownBy(() -> client.removeLink(chatId, url)).isInstanceOf(InvalidRequestParametersException.class);
    }
}
