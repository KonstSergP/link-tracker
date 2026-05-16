package backend.academy.linktracker.ai.service;

import backend.academy.linktracker.RawUpdateEvent;
import backend.academy.linktracker.ai.properties.FilteringProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class FilterService {

    private final FilteringProperties properties;

    public boolean shouldProcess(RawUpdateEvent update) {
        String description = update.getDescription().toString();
        String author = update.getAuthor().toString();

        if (description.length() < properties.getMinLength()) {
            log.debug("Событие {} отброшено: текст короче {} символов", update.getId(), properties.getMinLength());
            return false;
        }

        if (properties.getExcludedAuthors().contains(author)) {
            log.debug("Событие {} отброшено: автор '{}' исключен", update.getId(), author);
            return false;
        }

        String lowerDescription = description.toLowerCase();
        for (String stopWord : properties.getStopWords()) {
            if (lowerDescription.contains(stopWord.toLowerCase())) {
                log.debug("Событие {} отброшено: найдено стоп-слово '{}'", update.getId(), stopWord);
                return false;
            }
        }

        return true;
    }
}
