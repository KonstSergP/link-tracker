package backend.academy.linktracker.ai.service;

import static backend.academy.linktracker.ai.model.Priority.*;

import backend.academy.linktracker.ai.model.Priority;
import backend.academy.linktracker.ai.properties.PrioritizationProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class PrioritizationService {

    private final PrioritizationProperties properties;

    public Priority determinePriority(String text) {
        if (text == null || text.isBlank()) {
            return MEDIUM;
        }

        String lowerText = text.toLowerCase();

        boolean isHigh =
                properties.getHighKeywords().stream().anyMatch(keyword -> lowerText.contains(keyword.toLowerCase()));
        if (isHigh) {
            log.debug("Присвоен приоритет HIGH для текста: {}", text);
            return HIGH;
        }

        boolean isLow =
                properties.getLowKeywords().stream().anyMatch(keyword -> lowerText.contains(keyword.toLowerCase()));
        if (isLow) {
            log.debug("Присвоен приоритет LOW для текста: {}", text);
            return LOW;
        }

        log.debug("Присвоен приоритет MEDIUM для текста: {}", text);
        return MEDIUM;
    }
}
