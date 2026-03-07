package backend.academy.linktracker.scrapper;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.scrapper.controller.HttpControllerExceptionHandler;
import backend.academy.linktracker.scrapper.dto.ApiErrorResponse;
import backend.academy.linktracker.scrapper.exception.ChatAlreadyExistsException;
import backend.academy.linktracker.scrapper.exception.ChatNotExistException;
import backend.academy.linktracker.scrapper.exception.LinkAlreadyExistsException;
import backend.academy.linktracker.scrapper.exception.LinkNotExistException;
import org.junit.jupiter.api.Test;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

class HttpControllerExceptionHandlerTest {

    private final HttpControllerExceptionHandler handler = new HttpControllerExceptionHandler();

    @Test
    void handleValidationException() {
        var bindingResult = new BeanPropertyBindingResult(new Object(), "target");
        bindingResult.addError(new FieldError("target", "link", "must not be blank"));
        bindingResult.addError(new FieldError("target", "tags", "must not be null"));
        var ex = new MethodArgumentNotValidException(null, bindingResult);

        ApiErrorResponse response = handler.handleValidationException(ex);

        assertThat(response.description()).isEqualTo("Некорректные параметры запроса");
        assertThat(response.code()).isEqualTo("400");
        assertThat(response.exceptionName()).isEqualTo("MethodArgumentNotValidException");
        assertThat(response.exceptionMessage()).contains("link: must not be blank", "tags: must not be null");
        assertThat(response.stacktrace()).isNotEmpty();
    }

    @Test
    void handleChatNotExistException() {
        var ex = new ChatNotExistException();

        ApiErrorResponse response = handler.handleNotExistExceptions(ex);

        assertThat(response.code()).isEqualTo("404");
        assertThat(response.exceptionName()).isEqualTo("ChatNotExistException");
    }

    @Test
    void handleLinkNotExistException() {
        var ex = new LinkNotExistException();

        ApiErrorResponse response = handler.handleNotExistExceptions(ex);

        assertThat(response.exceptionName()).isEqualTo("LinkNotExistException");
    }

    @Test
    void handleChatAlreadyExistsException() {
        var ex = new ChatAlreadyExistsException();

        ApiErrorResponse response = handler.handleAlreadyExistsExceptions(ex);

        assertThat(response.code()).isEqualTo("409");
        assertThat(response.exceptionName()).isEqualTo("ChatAlreadyExistsException");
    }

    @Test
    void handleLinkAlreadyExistsException() {
        var ex = new LinkAlreadyExistsException();

        ApiErrorResponse response = handler.handleAlreadyExistsExceptions(ex);

        assertThat(response.exceptionName()).isEqualTo("LinkAlreadyExistsException");
    }
}
