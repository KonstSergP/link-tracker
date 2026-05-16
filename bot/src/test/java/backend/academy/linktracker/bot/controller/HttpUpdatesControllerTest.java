package backend.academy.linktracker.bot.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import backend.academy.linktracker.bot.configuration.RateLimitingFilter;
import backend.academy.linktracker.bot.controller.http.HttpControllerExceptionHandler;
import backend.academy.linktracker.bot.controller.http.HttpUpdatesController;
import backend.academy.linktracker.bot.dto.common.ApiErrorResponse;
import backend.academy.linktracker.bot.dto.link.LinkUpdateRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.request.SendMessage;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

@WebMvcTest(
        controllers = HttpUpdatesController.class,
        excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = RateLimitingFilter.class))
@TestPropertySource(properties = "app.scrapper.api-type=http")
class HttpUpdatesControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TelegramBot bot;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpControllerExceptionHandler handler = new HttpControllerExceptionHandler();

    @Test
    void updates_shouldSendMessagesToAllChats() throws Exception {
        LinkUpdateRequest update =
                new LinkUpdateRequest(1, "http://example.com", "Test description", null, List.of(1L, 2L, 3L));

        mockMvc.perform(post("/updates").contentType(APPLICATION_JSON).content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isOk());

        verify(bot, times(3)).execute(any(SendMessage.class));
    }

    @Test
    void updates_withInvalidBody_shouldReturnBadRequest() throws Exception {
        String invalidJson = "{\"tgChatIds\": [1, 2], \"description\": 123}";

        mockMvc.perform(post("/updates").contentType(APPLICATION_JSON).content(invalidJson))
                .andExpect(status().isBadRequest());

        verify(bot, never()).execute(any(SendMessage.class));
    }

    @Test
    void handleValidationException_shouldGetApiErrorResponse() {
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "target");
        bindingResult.addError(new FieldError("target", "tgChatIds", "must not be null"));
        bindingResult.addError(new FieldError("target", "description", "must not be blank"));
        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(null, bindingResult);

        ApiErrorResponse response = handler.handleValidationException(ex);

        assertThat(response.description()).isEqualTo("Некорректные параметры запроса");
        assertThat(response.code()).isEqualTo("400");
        assertThat(response.exceptionName()).isEqualTo("MethodArgumentNotValidException");
        assertThat(response.exceptionMessage())
                .contains("tgChatIds: must not be null", "description: must not be blank");
        assertThat(response.stacktrace()).isNotEmpty();
    }
}
