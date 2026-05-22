package backend.academy.linktracker.scrapper.client.bot;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import backend.academy.linktracker.grpc.BotServiceGrpc;
import backend.academy.linktracker.scrapper.dto.link.LinkUpdateRequest;
import backend.academy.linktracker.scrapper.exception.InvalidRequestParametersException;
import io.grpc.ManagedChannel;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.grpc.client.GrpcChannelFactory;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
public class GrpcBotClientTest {

    @Mock
    private GrpcChannelFactory channelFactory;

    @Mock
    private BotServiceGrpc.BotServiceBlockingStub botStub;

    @Captor
    private ArgumentCaptor<backend.academy.linktracker.grpc.LinkUpdate> updateCaptor;

    private GrpcBotClient client;

    @BeforeEach
    void setUp() {
        ManagedChannel mockChannel = mock(ManagedChannel.class);
        doReturn(mockChannel).when(channelFactory).createChannel(anyString());
        client = new GrpcBotClient(channelFactory);
        ReflectionTestUtils.setField(client, "bot", botStub);
    }

    @Test
    void sendUpdate_shouldSendValidGrpcRequest() {
        LinkUpdateRequest dto =
                new LinkUpdateRequest(1L, "https://example.com", "New update", null, List.of(123L, 456L));

        client.sendUpdate(dto);

        verify(botStub).sendUpdate(updateCaptor.capture());
        var captured = updateCaptor.getValue();

        assertThat(captured.getId()).isEqualTo(dto.id());
        assertThat(captured.getUrl()).isEqualTo(dto.url());
        assertThat(captured.getDescription()).isEqualTo(dto.description());
    }

    @Test
    void sendUpdate_whenGrpcReturnsInvalidArgument_shouldThrowInvalidRequestParametersException() {
        LinkUpdateRequest dto = new LinkUpdateRequest(1L, "https://example.com", "New update", null, List.of(123L));
        StatusRuntimeException grpcException = new StatusRuntimeException(Status.INVALID_ARGUMENT);
        when(botStub.sendUpdate(any(backend.academy.linktracker.grpc.LinkUpdate.class)))
                .thenThrow(grpcException);

        assertThatThrownBy(() -> client.sendUpdate(dto)).isInstanceOf(InvalidRequestParametersException.class);
    }
}
