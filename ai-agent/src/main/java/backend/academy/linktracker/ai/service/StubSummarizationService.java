package backend.academy.linktracker.ai.service;

import backend.academy.linktracker.ai.properties.SummarizationProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "ai-agent.summarization", name = "type", havingValue = "stub", matchIfMissing = true)
public class StubSummarizationService implements SummarizationService {

    private final SummarizationProperties properties;

    @Override
    public String summarize(String text) {
        if (text == null) {
            return "";
        }

        int threshold = properties.getThreshold();

        if (text.length() <= threshold) {
            return text;
        }

        log.info("Текст обрезан с {} до {} символов", text.length(), threshold);
        return text.substring(0, threshold) + "...";
    }
}
