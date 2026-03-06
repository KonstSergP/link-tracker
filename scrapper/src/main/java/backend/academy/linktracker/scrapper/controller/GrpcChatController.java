package backend.academy.linktracker.scrapper.controller;

import backend.academy.linktracker.grpc.ChatId;
import backend.academy.linktracker.grpc.Empty;
import backend.academy.linktracker.grpc.ScrapperChatServiceGrpc;
import backend.academy.linktracker.scrapper.exception.ChatAlreadyExistsException;
import backend.academy.linktracker.scrapper.exception.ChatNotExistException;
import backend.academy.linktracker.scrapper.repository.ChatRepository;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.grpc.server.service.GrpcService;

@GrpcService
@ConditionalOnProperty(prefix = "app.bot", name = "client-type", havingValue = "grpc")
@RequiredArgsConstructor
public class GrpcChatController extends ScrapperChatServiceGrpc.ScrapperChatServiceImplBase {

    private final ChatRepository chatRepository;
    private final LinkRepository linksRepository;

    public void registerChat(ChatId request, StreamObserver<Empty> responseObserver) {
        if (chatRepository.isChatRegistered(request.getChatId())) throw new ChatAlreadyExistsException();
        chatRepository.registerChat(request.getChatId());
        responseObserver.onNext(Empty.newBuilder().build());
        responseObserver.onCompleted();
    }

    public void deleteChat(ChatId request, StreamObserver<Empty> responseObserver) {
        if (!chatRepository.isChatRegistered(request.getChatId())) throw new ChatNotExistException();
        linksRepository.removeById(request.getChatId());
        chatRepository.removeChat(request.getChatId());
        responseObserver.onNext(Empty.newBuilder().build());
        responseObserver.onCompleted();
    }
}
