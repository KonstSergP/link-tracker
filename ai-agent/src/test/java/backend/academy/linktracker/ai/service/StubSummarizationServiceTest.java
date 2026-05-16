package backend.academy.linktracker.ai.service;

import backend.academy.linktracker.ai.properties.SummarizationProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class StubSummarizationServiceTest {

    private StubSummarizationService summarizationService;
    private SummarizationProperties properties;

    @BeforeEach
    void setUp() {
        properties = new SummarizationProperties();
        properties.setThreshold(50);

        summarizationService = new StubSummarizationService(properties);
    }

    @Test
    void shouldSummarizeLongText() {
        String originalText = "Это очень-очень длинный текст, который стопроцентно превышает лимит в пятьдесят символов, установленный для этого теста.";

        String result = summarizationService.summarize(originalText);

        assertThat(result)
                .hasSize(50 + 3)
                .endsWith("...")
                .startsWith("Это очень-очень длинный текст, который");
    }

    @Test
    void shouldNotSummarizeShortText() {
        String originalText = "Короткий текст";

        String result = summarizationService.summarize(originalText);

        assertThat(result).isEqualTo(originalText);
    }

    @Test
    void shouldHandleNull() {
        String result = summarizationService.summarize(null);
        assertThat(result).isEmpty();
    }
}
