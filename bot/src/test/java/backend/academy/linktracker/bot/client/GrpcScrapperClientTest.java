package backend.academy.linktracker.bot.client;

import static backend.academy.linktracker.bot.client.grpc.GrpcScrapperClient.ERROR_DETAILS_KEY;
import static io.grpc.Status.ALREADY_EXISTS;
import static io.grpc.Status.INTERNAL;
import static io.grpc.Status.INVALID_ARGUMENT;
import static io.grpc.Status.NOT_FOUND;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.bot.client.grpc.GrpcScrapperClient;
import backend.academy.linktracker.bot.exception.ChatAlreadyExistsException;
import backend.academy.linktracker.bot.exception.ChatNotExistException;
import backend.academy.linktracker.bot.exception.InvalidRequestParametersException;
import backend.academy.linktracker.bot.exception.LinkAlreadyExistsException;
import backend.academy.linktracker.bot.exception.LinkNotExistException;
import backend.academy.linktracker.bot.model.Link;
import backend.academy.linktracker.grpc.AddLinkRequest;
import backend.academy.linktracker.grpc.ApiErrorResponse;
import backend.academy.linktracker.grpc.ChatId;
import backend.academy.linktracker.grpc.Empty;
import backend.academy.linktracker.grpc.LinkResponse;
import backend.academy.linktracker.grpc.ListLinksResponse;
import backend.academy.linktracker.grpc.RemoveLinkRequest;
import backend.academy.linktracker.grpc.ScrapperChatServiceGrpc;
import backend.academy.linktracker.grpc.ScrapperLinkServiceGrpc;
import io.grpc.ManagedChannel;
import io.grpc.Metadata;
import io.grpc.StatusRuntimeException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.grpc.client.GrpcChannelFactory;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class GrpcScrapperClientTest {

    @Mock
    private GrpcChannelFactory channelFactory;

    @Mock
    private ScrapperChatServiceGrpc.ScrapperChatServiceBlockingStub chatStub;

    @Mock
    private ScrapperLinkServiceGrpc.ScrapperLinkServiceBlockingStub linkStub;

    private GrpcScrapperClient client;

    @BeforeEach
    void setUp() {
        ManagedChannel mockChannel = mock(ManagedChannel.class);
        doReturn(mockChannel).when(channelFactory).createChannel(anyString());
        client = new GrpcScrapperClient(channelFactory);
        ReflectionTestUtils.setField(client, "chatService", chatStub);
        ReflectionTestUtils.setField(client, "linkService", linkStub);
    }

    @Test
    void registerChat_shouldCallChatService() {
        long chatId = 123L;
        when(chatStub.registerChat(any(ChatId.class))).thenReturn(Empty.getDefaultInstance());

        client.registerChat(chatId);

        verify(chatStub).registerChat(ChatId.newBuilder().setChatId(chatId).build());
    }

    @Test
    void registerChat_whenAlreadyExistsWithChat_shouldThrow() {
        long chatId = 123L;
        Metadata metadata = new Metadata();
        metadata.put(
                ERROR_DETAILS_KEY,
                ApiErrorResponse.newBuilder()
                        .setExceptionName("ChatAlreadyExistsException")
                        .build());
        StatusRuntimeException grpcException = new StatusRuntimeException(ALREADY_EXISTS, metadata);
        when(chatStub.registerChat(any(ChatId.class))).thenThrow(grpcException);

        assertThatThrownBy(() -> client.registerChat(chatId)).isInstanceOf(ChatAlreadyExistsException.class);
    }

    @Test
    void registerChat_whenAlreadyExistsWithLink_shouldThrow() {
        long chatId = 123L;
        Metadata metadata = new Metadata();
        metadata.put(
                ERROR_DETAILS_KEY,
                ApiErrorResponse.newBuilder()
                        .setExceptionName("LinkAlreadyExistsException")
                        .build());
        StatusRuntimeException grpcException = new StatusRuntimeException(ALREADY_EXISTS, metadata);
        when(chatStub.registerChat(any(ChatId.class))).thenThrow(grpcException);

        assertThatThrownBy(() -> client.registerChat(chatId)).isInstanceOf(LinkAlreadyExistsException.class);
    }

    @Test
    void registerChat_whenInvalidArgument_shouldThrow() {
        long chatId = 123L;
        Metadata metadata = new Metadata();
        metadata.put(
                ERROR_DETAILS_KEY,
                ApiErrorResponse.newBuilder()
                        .setExceptionName("InvalidRequestParametersException")
                        .build());
        StatusRuntimeException grpcException = new StatusRuntimeException(INVALID_ARGUMENT, metadata);
        when(chatStub.registerChat(any(ChatId.class))).thenThrow(grpcException);

        assertThatThrownBy(() -> client.registerChat(chatId)).isInstanceOf(InvalidRequestParametersException.class);
    }

    @Test
    void registerChat_whenOtherGrpcError_shouldThrow() {
        long chatId = 123L;
        StatusRuntimeException grpcException = new StatusRuntimeException(INTERNAL);
        when(chatStub.registerChat(any(ChatId.class))).thenThrow(grpcException);

        assertThatThrownBy(() -> client.registerChat(chatId));
    }

    @Test
    void removeChat_shouldCallChatService() {
        long chatId = 123L;
        when(chatStub.deleteChat(any(ChatId.class))).thenReturn(Empty.getDefaultInstance());

        client.removeChat(chatId);

        verify(chatStub).deleteChat(ChatId.newBuilder().setChatId(chatId).build());
    }

    @Test
    void removeChat_whenNotFoundWithChat_shouldThrow() {
        long chatId = 123L;
        Metadata metadata = new Metadata();
        metadata.put(
                ERROR_DETAILS_KEY,
                ApiErrorResponse.newBuilder()
                        .setExceptionName("ChatNotExistException")
                        .build());
        StatusRuntimeException grpcException = new StatusRuntimeException(NOT_FOUND, metadata);
        when(chatStub.deleteChat(any(ChatId.class))).thenThrow(grpcException);

        assertThatThrownBy(() -> client.removeChat(chatId)).isInstanceOf(ChatNotExistException.class);
    }

    @Test
    void removeChat_whenNotFoundWithLink_shouldThrow() {
        long chatId = 123L;
        Metadata metadata = new Metadata();
        metadata.put(
                ERROR_DETAILS_KEY,
                ApiErrorResponse.newBuilder()
                        .setExceptionName("LinkNotExistException")
                        .build());
        StatusRuntimeException grpcException = new StatusRuntimeException(NOT_FOUND, metadata);
        when(chatStub.deleteChat(any(ChatId.class))).thenThrow(grpcException);

        assertThatThrownBy(() -> client.removeChat(chatId)).isInstanceOf(LinkNotExistException.class);
    }

    @Test
    void getLinks_shouldCallLinkServiceAndMapResponse() {
        long chatId = 123L;
        ListLinksResponse grpcResponse = ListLinksResponse.newBuilder()
                .addLinks(backend.academy.linktracker.grpc.LinkResponse.newBuilder()
                        .setUrl("https://github.com/user/repo")
                        .addTags("java")
                        .addFilters("filter1")
                        .build())
                .addLinks(backend.academy.linktracker.grpc.LinkResponse.newBuilder()
                        .setUrl("https://stackoverflow.com/questions/12345")
                        .build())
                .build();
        when(linkStub.getLinks(any(ChatId.class))).thenReturn(grpcResponse);

        List<Link> result = client.getLinks(chatId);

        assertThat(result).hasSize(2);
        assertThat(result.getFirst().url()).isEqualTo("https://github.com/user/repo");
        assertThat(result.getFirst().tags()).containsExactly("java");
        assertThat(result.getFirst().filters()).containsExactly("filter1");
        assertThat(result.get(1).url()).isEqualTo("https://stackoverflow.com/questions/12345");
        assertThat(result.get(1).tags()).isEmpty();
        assertThat(result.get(1).filters()).isEmpty();

        verify(linkStub).getLinks(ChatId.newBuilder().setChatId(chatId).build());
    }

    @Test
    void getLinks_whenNotFoundWithChat_shouldThrow() {
        long chatId = 123L;
        Metadata metadata = new Metadata();
        metadata.put(
                ERROR_DETAILS_KEY,
                ApiErrorResponse.newBuilder()
                        .setExceptionName("ChatNotExistException")
                        .build());
        StatusRuntimeException grpcException = new StatusRuntimeException(NOT_FOUND, metadata);
        when(linkStub.getLinks(any(ChatId.class))).thenThrow(grpcException);

        assertThatThrownBy(() -> client.getLinks(chatId)).isInstanceOf(ChatNotExistException.class);
    }

    @Test
    void getLinks_whenNotFoundWithLink_shouldThrow() {
        long chatId = 123L;
        Metadata metadata = new Metadata();
        metadata.put(
                ERROR_DETAILS_KEY,
                ApiErrorResponse.newBuilder()
                        .setExceptionName("LinkNotExistException")
                        .build());
        StatusRuntimeException grpcException = new StatusRuntimeException(NOT_FOUND, metadata);
        when(linkStub.getLinks(any(ChatId.class))).thenThrow(grpcException);

        assertThatThrownBy(() -> client.getLinks(chatId)).isInstanceOf(LinkNotExistException.class);
    }

    @Test
    void addLink_shouldCallLinkServiceWithCorrectRequest() {
        long chatId = 123L;
        Link link = new Link("https://github.com/user/repo", List.of("tag1", "tag2"), List.of("filter"));
        when(linkStub.addLink(any(AddLinkRequest.class))).thenReturn(LinkResponse.getDefaultInstance());

        client.addLink(chatId, link);

        AddLinkRequest expected = AddLinkRequest.newBuilder()
                .setChatId(chatId)
                .setUrl("https://github.com/user/repo")
                .addAllTags(List.of("tag1", "tag2"))
                .addAllFilters(List.of("filter"))
                .build();
        verify(linkStub).addLink(expected);
    }

    @Test
    void addLink_withNullTagsAndFilters_shouldCallWithEmptyLists() {
        long chatId = 123L;
        Link link = new Link("https://github.com/user/repo", null, null);
        when(linkStub.addLink(any(AddLinkRequest.class))).thenReturn(LinkResponse.getDefaultInstance());

        client.addLink(chatId, link);

        AddLinkRequest expected = AddLinkRequest.newBuilder()
                .setChatId(chatId)
                .setUrl("https://github.com/user/repo")
                .addAllTags(List.of())
                .addAllFilters(List.of())
                .build();
        verify(linkStub).addLink(expected);
    }

    @Test
    void addLink_whenAlreadyExistsWithLink_shouldThrow() {
        long chatId = 123L;
        Link link = new Link("url", List.of(), List.of());
        Metadata metadata = new Metadata();
        metadata.put(
                ERROR_DETAILS_KEY,
                ApiErrorResponse.newBuilder()
                        .setExceptionName("LinkAlreadyExistsException")
                        .build());
        StatusRuntimeException grpcException = new StatusRuntimeException(ALREADY_EXISTS, metadata);
        when(linkStub.addLink(any(AddLinkRequest.class))).thenThrow(grpcException);

        assertThatThrownBy(() -> client.addLink(chatId, link)).isInstanceOf(LinkAlreadyExistsException.class);
    }

    @Test
    void addLink_whenAlreadyExistsWithChat_shouldThrow() {
        long chatId = 123L;
        Link link = new Link("url", List.of(), List.of());
        Metadata metadata = new Metadata();
        metadata.put(
                ERROR_DETAILS_KEY,
                ApiErrorResponse.newBuilder()
                        .setExceptionName("ChatAlreadyExistsException")
                        .build());
        StatusRuntimeException grpcException = new StatusRuntimeException(ALREADY_EXISTS, metadata);
        when(linkStub.addLink(any(AddLinkRequest.class))).thenThrow(grpcException);

        assertThatThrownBy(() -> client.addLink(chatId, link)).isInstanceOf(ChatAlreadyExistsException.class);
    }

    @Test
    void addLink_whenInvalidArgument_shouldThrow() {
        long chatId = 123L;
        Link link = new Link("url", List.of(), List.of());
        Metadata metadata = new Metadata();
        metadata.put(
                ERROR_DETAILS_KEY,
                ApiErrorResponse.newBuilder()
                        .setExceptionName("InvalidRequestParametersException")
                        .build());
        StatusRuntimeException grpcException = new StatusRuntimeException(INVALID_ARGUMENT, metadata);
        when(linkStub.addLink(any(AddLinkRequest.class))).thenThrow(grpcException);

        assertThatThrownBy(() -> client.addLink(chatId, link)).isInstanceOf(InvalidRequestParametersException.class);
    }

    @Test
    void removeLink_shouldCallLinkServiceWithCorrectRequest() {
        long chatId = 123L;
        String url = "https://github.com/user/repo";
        when(linkStub.removeLink(any(RemoveLinkRequest.class)))
                .thenReturn(backend.academy.linktracker.grpc.LinkResponse.getDefaultInstance());

        client.removeLink(chatId, url);

        RemoveLinkRequest expected =
                RemoveLinkRequest.newBuilder().setChatId(chatId).setLink(url).build();
        verify(linkStub).removeLink(expected);
    }

    @Test
    void removeLink_whenNotFoundWithLink_shouldThrow() {
        long chatId = 123L;
        String url = "url";
        Metadata metadata = new Metadata();
        metadata.put(
                ERROR_DETAILS_KEY,
                ApiErrorResponse.newBuilder()
                        .setExceptionName("LinkNotExistException")
                        .build());
        StatusRuntimeException grpcException = new StatusRuntimeException(NOT_FOUND, metadata);
        when(linkStub.removeLink(any(RemoveLinkRequest.class))).thenThrow(grpcException);

        assertThatThrownBy(() -> client.removeLink(chatId, url)).isInstanceOf(LinkNotExistException.class);
    }

    @Test
    void removeLink_whenNotFoundWithChat_shouldThrow() {
        long chatId = 123L;
        String url = "url";
        Metadata metadata = new Metadata();
        metadata.put(
                ERROR_DETAILS_KEY,
                ApiErrorResponse.newBuilder()
                        .setExceptionName("ChatNotExistException")
                        .build());
        StatusRuntimeException grpcException = new StatusRuntimeException(NOT_FOUND, metadata);
        when(linkStub.removeLink(any(RemoveLinkRequest.class))).thenThrow(grpcException);

        assertThatThrownBy(() -> client.removeLink(chatId, url)).isInstanceOf(ChatNotExistException.class);
    }

    @Test
    void removeLink_whenInvalidArgument_shouldThrow() {
        long chatId = 123L;
        String url = "url";
        Metadata metadata = new Metadata();
        metadata.put(
                ERROR_DETAILS_KEY,
                ApiErrorResponse.newBuilder()
                        .setExceptionName("InvalidRequestParametersException")
                        .build());
        StatusRuntimeException grpcException = new StatusRuntimeException(INVALID_ARGUMENT, metadata);
        when(linkStub.removeLink(any(RemoveLinkRequest.class))).thenThrow(grpcException);

        assertThatThrownBy(() -> client.removeLink(chatId, url)).isInstanceOf(InvalidRequestParametersException.class);
    }
}
