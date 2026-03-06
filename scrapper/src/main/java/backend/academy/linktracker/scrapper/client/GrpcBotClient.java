package backend.academy.linktracker.scrapper.client;

import static backend.academy.linktracker.grpc.BotServiceGrpc.newBlockingStub;
import static io.grpc.protobuf.ProtoUtils.keyForProto;

import backend.academy.linktracker.grpc.ApiErrorResponse;
import backend.academy.linktracker.grpc.BotServiceGrpc.BotServiceBlockingStub;
import backend.academy.linktracker.grpc.LinkUpdate;
import backend.academy.linktracker.scrapper.exception.InvalidRequestParametersException;
import io.grpc.Metadata;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import java.util.function.Supplier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.grpc.client.GrpcChannelFactory;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(prefix = "app.bot", name = "client-type", havingValue = "grpc")
public class GrpcBotClient implements BotClient {

    public static final Metadata.Key<ApiErrorResponse> ERROR_DETAILS_KEY =
            keyForProto(ApiErrorResponse.getDefaultInstance());

    private final BotServiceBlockingStub bot;

    public GrpcBotClient(GrpcChannelFactory factory) {
        this.bot = newBlockingStub(factory.createChannel("bot"));
    }

    @Override
    public void sendUpdate(backend.academy.linktracker.scrapper.dto.LinkUpdate upd) {
        LinkUpdate update = LinkUpdate.newBuilder()
                .setId(upd.id())
                .setUrl(upd.url())
                .setDescription(upd.description())
                .addAllTgChatIds(upd.tgChatIds())
                .build();
        execute(() -> bot.sendUpdate(update));
    }

    private <T> void execute(Supplier<T> request) {
        try {
            request.get();
        } catch (StatusRuntimeException e) {
            if (e.getStatus().getCode() == Status.Code.INVALID_ARGUMENT) {
                throw new InvalidRequestParametersException();
            }
            throw new RuntimeException("Неожиданная ошибка gRPC: " + e.getMessage(), e);
        }
    }
}
