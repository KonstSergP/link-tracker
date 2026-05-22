package backend.academy.linktracker.ai.service;

import backend.academy.linktracker.ai.model.Priority;
import backend.academy.linktracker.ai.properties.PrioritizationProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static backend.academy.linktracker.ai.model.Priority.*;
import static org.assertj.core.api.Assertions.assertThat;

class PrioritizationServiceTest {

    private PrioritizationService prioritizationService;

    @BeforeEach
    void setUp() {
        PrioritizationProperties properties = new PrioritizationProperties();
        properties.setHighKeywords(List.of("critical", "urgent", "breaking"));
        properties.setLowKeywords(List.of("minor", "typo", "chore"));

        prioritizationService = new PrioritizationService(properties);
    }

    @Test
    void shouldReturnHighPriority() {
        String text = "We have a critical bug in production!";
        Priority priority = prioritizationService.determinePriority(text);
        assertThat(priority).isEqualTo(HIGH);
    }

    @Test
    void shouldReturnMediumPriority() {
        String text = "Implemented new feature for user profile.";
        Priority priority = prioritizationService.determinePriority(text);
        assertThat(priority).isEqualTo(MEDIUM);
    }

    @Test
    void shouldReturnLowPriority() {
        String text = "Fix typo in readme file.";
        Priority priority = prioritizationService.determinePriority(text);
        assertThat(priority).isEqualTo(LOW);
    }

    @Test
    void shouldReturnHighWhenBothPresent() {
        String text = "Critical: fix minor typo.";
        Priority priority = prioritizationService.determinePriority(text);
        assertThat(priority).isEqualTo(HIGH);
    }

    @Test
    void shouldReturnMediumForNullOrBlank() {
        assertThat(prioritizationService.determinePriority(null)).isEqualTo(MEDIUM);
        assertThat(prioritizationService.determinePriority("   ")).isEqualTo(MEDIUM);
    }
}
