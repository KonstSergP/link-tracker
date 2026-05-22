package backend.academy.linktracker.ai.service;

import backend.academy.linktracker.ai.properties.SummarizationProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "ai-agent.summarization", name = "type", havingValue = "ai")
public class AiSummarizationService implements SummarizationService {

    private final SummarizationProperties properties;
    private final RestClient restClient = RestClient.create();

    @Override
    public String summarize(String text) {
        if (text == null) return "";

        if (text.length() <= properties.getThreshold()) {
            return text;
        }

        if (properties.getApiToken() == null || properties.getApiToken().isBlank()) {
            log.warn("Токен для AI API не настроен. Используется заглушка.");
            return fallbackSummarize(text);
        }
        log.info("AI Суммаризация для текста длиной {} символов", text.length());

        try {
            List<HuggingFaceResponse> response = restClient
                    .post()
                    .uri(properties.getApiUrl())
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + properties.getApiToken())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new HuggingFaceRequest(text))
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});

            if (response != null && !response.isEmpty() && response.getFirst().summaryText() != null) {
                return response.getFirst().summaryText();
            }

            log.warn("Не удалось извлечь summary_text из ответа AI, используется заглушку");
            return fallbackSummarize(text);

        } catch (Exception e) {
            log.error("Ошибка при вызове AI API", e);
            return fallbackSummarize(text);
        }
    }

    private String fallbackSummarize(String text) {
        return text.substring(0, properties.getThreshold()) + "...";
    }

    private record HuggingFaceRequest(String inputs) {}

    private record HuggingFaceResponse(
            @JsonProperty("summary_text") String summaryText) {}
}
