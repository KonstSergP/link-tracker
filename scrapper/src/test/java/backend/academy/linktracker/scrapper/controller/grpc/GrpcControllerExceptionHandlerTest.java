package backend.academy.linktracker.scrapper.controller.grpc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import backend.academy.linktracker.grpc.ApiErrorResponse;
import backend.academy.linktracker.scrapper.exception.ChatAlreadyExistsException;
import backend.academy.linktracker.scrapper.exception.ChatNotExistException;
import backend.academy.linktracker.scrapper.exception.InvalidRequestParametersException;
import io.grpc.Status;
import io.grpc.StatusException;
import org.junit.jupiter.api.Test;

class GrpcControllerExceptionHandlerTest {

    private final GrpcControllerExceptionHandler handler = new GrpcControllerExceptionHandler();

    @Test
    void handleException_shouldReturnNotFound_forChatNotExistException() {
        StatusException statusException = handler.handleException(new ChatNotExistException());

        assertEquals(Status.NOT_FOUND.getCode(), statusException.getStatus().getCode());

        ApiErrorResponse details = statusException.getTrailers().get(GrpcControllerExceptionHandler.ERROR_DETAILS_KEY);
        assertNotNull(details);
        assertEquals("404", details.getCode());
        assertEquals("ChatNotExistException", details.getExceptionName());
    }

    @Test
    void handleException_shouldReturnAlreadyExists_forChatAlreadyExistsException() {
        StatusException statusException = handler.handleException(new ChatAlreadyExistsException());

        assertEquals(
                Status.ALREADY_EXISTS.getCode(), statusException.getStatus().getCode());

        ApiErrorResponse details = statusException.getTrailers().get(GrpcControllerExceptionHandler.ERROR_DETAILS_KEY);
        assertNotNull(details);
        assertEquals("409", details.getCode());
        assertEquals("ChatAlreadyExistsException", details.getExceptionName());
    }

    @Test
    void handleException_shouldReturnInvalidArgument_forInvalidRequestParametersException() {
        StatusException statusException = handler.handleException(new InvalidRequestParametersException());

        assertEquals(
                Status.INVALID_ARGUMENT.getCode(), statusException.getStatus().getCode());

        ApiErrorResponse details = statusException.getTrailers().get(GrpcControllerExceptionHandler.ERROR_DETAILS_KEY);
        assertNotNull(details);
        assertEquals("400", details.getCode());
        assertEquals("InvalidRequestParametersException", details.getExceptionName());
    }

    @Test
    void handleException_shouldReturnInternal_forUnknownException() {
        StatusException statusException = handler.handleException(new RuntimeException("Some unknown error"));

        assertEquals(Status.INTERNAL.getCode(), statusException.getStatus().getCode());

        ApiErrorResponse details = statusException.getTrailers().get(GrpcControllerExceptionHandler.ERROR_DETAILS_KEY);
        assertNotNull(details);
        assertEquals("500", details.getCode());
    }
}
