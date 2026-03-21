package backend.academy.linktracker.scrapper.controller;

import backend.academy.linktracker.grpc.ChatId;
import backend.academy.linktracker.grpc.Empty;
import backend.academy.linktracker.grpc.ScrapperChatServiceGrpc;
import backend.academy.linktracker.scrapper.exception.ChatAlreadyExistsException;
import backend.academy.linktracker.scrapper.exception.ChatNotExistException;
import backend.academy.linktracker.scrapper.repository.ChatRepository;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import backend.academy.linktracker.scrapper.service.TgChatService;
import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.grpc.server.service.GrpcService;

@GrpcService
@ConditionalOnProperty(prefix = "app.bot", name = "client-type", havingValue = "grpc")
@RequiredArgsConstructor
public class GrpcChatController extends ScrapperChatServiceGrpc.ScrapperChatServiceImplBase {

    private final TgChatService chatService;

    public void registerChat(ChatId request, StreamObserver<Empty> responseObserver) {
        chatService.register(request.getChatId());
        responseObserver.onNext(Empty.newBuilder().build());
        responseObserver.onCompleted();
    }

    public void deleteChat(ChatId request, StreamObserver<Empty> responseObserver) {
        chatService.unregister(request.getChatId());
        responseObserver.onNext(Empty.newBuilder().build());
        responseObserver.onCompleted();
    }
}
