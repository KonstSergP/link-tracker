package backend.academy.linktracker.scrapper.controller.grpc;

import static io.grpc.Status.ALREADY_EXISTS;
import static io.grpc.Status.INTERNAL;
import static io.grpc.Status.INVALID_ARGUMENT;
import static io.grpc.Status.NOT_FOUND;
import static io.grpc.protobuf.ProtoUtils.keyForProto;

import backend.academy.linktracker.grpc.ApiErrorResponse;
import backend.academy.linktracker.scrapper.exception.ChatAlreadyExistsException;
import backend.academy.linktracker.scrapper.exception.ChatNotExistException;
import backend.academy.linktracker.scrapper.exception.InvalidRequestParametersException;
import backend.academy.linktracker.scrapper.exception.LinkAlreadyExistsException;
import backend.academy.linktracker.scrapper.exception.LinkNotExistException;
import io.grpc.Metadata;
import io.grpc.Metadata.Key;
import io.grpc.Status;
import io.grpc.StatusException;
import java.util.Arrays;
import org.jspecify.annotations.Nullable;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.grpc.server.exception.GrpcExceptionHandler;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "app.bot", name = "client-type", havingValue = "grpc")
public class GrpcControllerExceptionHandler implements GrpcExceptionHandler {
    public static final Key<ApiErrorResponse> ERROR_DETAILS_KEY = keyForProto(ApiErrorResponse.getDefaultInstance());

    @Override
    public StatusException handleException(@Nullable Throwable e) {
        if (e instanceof ChatNotExistException || e instanceof LinkNotExistException) {
            return createGrpcException(NOT_FOUND, "Чат или ссылка не существует", "404", (Exception) e);
        }
        if (e instanceof ChatAlreadyExistsException || e instanceof LinkAlreadyExistsException) {
            return createGrpcException(ALREADY_EXISTS, "Чат или ссылка уже существует", "409", (Exception) e);
        }
        if (e instanceof InvalidRequestParametersException) {
            return createGrpcException(INVALID_ARGUMENT, "Некорректные параметры запроса", "400", (Exception) e);
        }
        return createGrpcException(INTERNAL, "Внутренняя ошибка сервера", "500", new RuntimeException(e));
    }

    private StatusException createGrpcException(Status status, String description, String code, Exception e) {
        ApiErrorResponse errorPayload = ApiErrorResponse.newBuilder()
                .setDescription(description)
                .setCode(code)
                .setExceptionName(e.getClass().getSimpleName())
                .setExceptionMessage(e.getMessage() != null ? e.getMessage() : "")
                .addAllStacktrace(Arrays.stream(e.getStackTrace())
                        .map(StackTraceElement::toString)
                        .toList())
                .build();

        Metadata trailers = new Metadata();
        trailers.put(ERROR_DETAILS_KEY, errorPayload);
        return status.withDescription(e.getMessage()).asException(trailers);
    }
}
