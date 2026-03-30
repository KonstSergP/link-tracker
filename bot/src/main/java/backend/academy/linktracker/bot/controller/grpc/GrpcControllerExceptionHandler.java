package backend.academy.linktracker.bot.controller.grpc;

import static io.grpc.Status.INVALID_ARGUMENT;
import static io.grpc.protobuf.ProtoUtils.keyForProto;

import backend.academy.linktracker.grpc.ApiErrorResponse;
import io.grpc.Metadata;
import io.grpc.Metadata.Key;
import io.grpc.Status;
import io.grpc.StatusException;
import java.util.Arrays;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.grpc.server.exception.GrpcExceptionHandler;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "app.scrapper", name = "client-type", havingValue = "grpc")
public class GrpcControllerExceptionHandler implements GrpcExceptionHandler {

    public static final Key<ApiErrorResponse> ERROR_DETAILS_KEY = keyForProto(ApiErrorResponse.getDefaultInstance());

    @Override
    public StatusException handleException(Throwable exception) {
        ApiErrorResponse errorResponse = ApiErrorResponse.newBuilder()
                .setDescription("Некорректные параметры запроса")
                .setCode("400")
                .setExceptionName(exception.getClass().getSimpleName())
                .setExceptionMessage(exception.getMessage())
                .addAllStacktrace(Arrays.stream(exception.getStackTrace())
                        .map(StackTraceElement::toString)
                        .toList())
                .build();

        Metadata trailers = new Metadata();
        trailers.put(ERROR_DETAILS_KEY, errorResponse);

        Status status = INVALID_ARGUMENT.withDescription(exception.getMessage());
        return status.asException(trailers);
    }
}
