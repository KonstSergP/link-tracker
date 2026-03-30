package backend.academy.linktracker.bot.controller.grpc;

import backend.academy.linktracker.grpc.BotServiceGrpc;
import backend.academy.linktracker.grpc.Empty;
import backend.academy.linktracker.grpc.LinkUpdate;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.request.SendMessage;
import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.grpc.server.service.GrpcService;

@GrpcService
@ConditionalOnProperty(prefix = "app.scrapper", name = "client-type", havingValue = "grpc")
@RequiredArgsConstructor
public class GrpcUpdatesController extends BotServiceGrpc.BotServiceImplBase {

    private final TelegramBot bot;

    @Override
    public void sendUpdate(LinkUpdate request, StreamObserver<Empty> responseObserver) {
        for (long id : request.getTgChatIdsList()) {
            var sendMessage = new SendMessage(id, request.getDescription());
            bot.execute(sendMessage);
        }
        responseObserver.onNext(Empty.newBuilder().build());
        responseObserver.onCompleted();
    }
}
