package backend.academy.linktracker.scrapper.controller.grpc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

import backend.academy.linktracker.grpc.ChatId;
import backend.academy.linktracker.grpc.Empty;
import backend.academy.linktracker.scrapper.exception.ChatAlreadyExistsException;
import backend.academy.linktracker.scrapper.exception.ChatNotExistException;
import backend.academy.linktracker.scrapper.service.TgChatService;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GrpcChatControllerTest {

    @Mock
    private TgChatService chatService;

    @Mock
    private StreamObserver<Empty> responseObserver;

    @InjectMocks
    private GrpcChatController chatController;

    @Test
    void registerChat_shouldCallServiceAndReturnEmpty() {
        ChatId request = ChatId.newBuilder().setChatId(1L).build();

        chatController.registerChat(request, responseObserver);

        verify(chatService).register(1L);
        verify(responseObserver).onNext(any(Empty.class));
        verify(responseObserver).onCompleted();
    }

    @Test
    void deleteChat_shouldCallServiceAndReturnEmpty() {
        ChatId request = ChatId.newBuilder().setChatId(1L).build();

        chatController.deleteChat(request, responseObserver);

        verify(chatService).unregister(1L);
        verify(responseObserver).onNext(any(Empty.class));
        verify(responseObserver).onCompleted();
    }

    @Test
    void registerChat_shouldThrowException_whenChatExists() {
        ChatId request = ChatId.newBuilder().setChatId(1L).build();
        doThrow(new ChatAlreadyExistsException()).when(chatService).register(1L);

        Assertions.assertThrows(
                ChatAlreadyExistsException.class, () -> chatController.registerChat(request, responseObserver));
    }

    @Test
    void deleteChat_shouldThrowException_whenChatNotExists() {
        ChatId request = ChatId.newBuilder().setChatId(1L).build();
        doThrow(new ChatNotExistException()).when(chatService).unregister(1L);

        Assertions.assertThrows(
                ChatNotExistException.class, () -> chatController.deleteChat(request, responseObserver));
    }
}
