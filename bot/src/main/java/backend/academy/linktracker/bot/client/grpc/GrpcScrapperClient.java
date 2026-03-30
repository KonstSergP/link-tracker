package backend.academy.linktracker.bot.client.grpc;

import static io.grpc.protobuf.ProtoUtils.keyForProto;

import backend.academy.linktracker.bot.client.ScrapperClient;
import backend.academy.linktracker.bot.exception.ChatAlreadyExistsException;
import backend.academy.linktracker.bot.exception.ChatNotExistException;
import backend.academy.linktracker.bot.exception.InvalidRequestParametersException;
import backend.academy.linktracker.bot.exception.LinkAlreadyExistsException;
import backend.academy.linktracker.bot.exception.LinkNotExistException;
import backend.academy.linktracker.bot.model.Link;
import backend.academy.linktracker.grpc.AddLinkRequest;
import backend.academy.linktracker.grpc.ApiErrorResponse;
import backend.academy.linktracker.grpc.ChatId;
import backend.academy.linktracker.grpc.ListLinksResponse;
import backend.academy.linktracker.grpc.RemoveLinkRequest;
import backend.academy.linktracker.grpc.ScrapperChatServiceGrpc;
import backend.academy.linktracker.grpc.ScrapperChatServiceGrpc.ScrapperChatServiceBlockingStub;
import backend.academy.linktracker.grpc.ScrapperLinkServiceGrpc;
import backend.academy.linktracker.grpc.ScrapperLinkServiceGrpc.ScrapperLinkServiceBlockingStub;
import io.grpc.Metadata;
import io.grpc.Metadata.Key;
import io.grpc.StatusRuntimeException;
import java.util.List;
import java.util.function.Supplier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.grpc.client.GrpcChannelFactory;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(prefix = "app.scrapper", name = "client-type", havingValue = "grpc")
public class GrpcScrapperClient implements ScrapperClient {
    public static final Key<ApiErrorResponse> ERROR_DETAILS_KEY = keyForProto(ApiErrorResponse.getDefaultInstance());

    private final ScrapperChatServiceBlockingStub chatService;
    private final ScrapperLinkServiceBlockingStub linkService;

    public GrpcScrapperClient(GrpcChannelFactory factory) {
        this.chatService = ScrapperChatServiceGrpc.newBlockingStub(factory.createChannel("scrapper"));
        this.linkService = ScrapperLinkServiceGrpc.newBlockingStub(factory.createChannel("scrapper"));
    }

    @Override
    public void registerChat(long chatId) {
        execute(() ->
                chatService.registerChat(ChatId.newBuilder().setChatId(chatId).build()));
    }

    @Override
    public void removeChat(long chatId) {
        execute(() ->
                chatService.deleteChat(ChatId.newBuilder().setChatId(chatId).build()));
    }

    @Override
    public List<Link> getLinks(long chatId) {
        ListLinksResponse response = execute(
                () -> linkService.getLinks(ChatId.newBuilder().setChatId(chatId).build()));

        return response.getLinksList().stream()
                .map(l -> new Link(l.getUrl(), l.getTagsList(), l.getFiltersList()))
                .toList();
    }

    @Override
    public void addLink(long chatId, Link link) {
        AddLinkRequest request = AddLinkRequest.newBuilder()
                .setChatId(chatId)
                .setUrl(link.url())
                .addAllTags(link.tags() != null ? link.tags() : List.of())
                .addAllFilters(link.filters() != null ? link.filters() : List.of())
                .build();

        execute(() -> linkService.addLink(request));
    }

    @Override
    public void removeLink(long chatId, String url) {
        RemoveLinkRequest request =
                RemoveLinkRequest.newBuilder().setChatId(chatId).setLink(url).build();
        execute(() -> linkService.removeLink(request));
    }

    private <T> T execute(Supplier<T> request) {
        try {
            return request.get();
        } catch (StatusRuntimeException e) {
            Metadata trailers = e.getTrailers();
            String exceptionName = "";

            if (trailers != null && trailers.containsKey(ERROR_DETAILS_KEY)) {
                ApiErrorResponse errorResponse = trailers.get(ERROR_DETAILS_KEY);
                if (errorResponse != null) exceptionName = errorResponse.getExceptionName();
            }
            switch (e.getStatus().getCode()) {
                case ALREADY_EXISTS -> {
                    if (exceptionName.contains("Chat")) throw new ChatAlreadyExistsException();
                    else throw new LinkAlreadyExistsException();
                }
                case NOT_FOUND -> {
                    if (exceptionName.contains("Chat")) throw new ChatNotExistException();
                    else throw new LinkNotExistException();
                }
                case INVALID_ARGUMENT -> throw new InvalidRequestParametersException();
                default -> throw new RuntimeException("Неожиданная ошибка gRPC: " + e.getMessage(), e);
            }
        }
    }
}
