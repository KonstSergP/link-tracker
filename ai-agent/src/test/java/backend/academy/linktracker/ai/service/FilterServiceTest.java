package backend.academy.linktracker.ai.service;

import backend.academy.linktracker.RawUpdateEvent;
import backend.academy.linktracker.ai.properties.FilteringProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class FilterServiceTest {

    private FilterService filterService;
    private FilteringProperties properties;

    @BeforeEach
    void setUp() {
        properties = new FilteringProperties();
        properties.setMinLength(20);
        properties.setExcludedAuthors(List.of("bot-user", "spammer"));
        properties.setStopWords(List.of("spam", "ads", "купи слона"));

        filterService = new FilterService(properties);
    }

    @Test
    void shouldProcessValidUpdate() {
        RawUpdateEvent update = RawUpdateEvent.newBuilder()
                .setId(1L)
                .setUrl("https://github.com/test/test")
                .setDescription("Это очень длинное и полезное сообщение без плохих слов.")
                .setAuthor("good-user")
                .setTgChatIds(List.of(123L))
                .build();

        assertThat(filterService.shouldProcess(update)).isTrue();
    }

    @Test
    void shouldRejectShortDescription() {
        RawUpdateEvent update = RawUpdateEvent.newBuilder()
                .setId(1L)
                .setUrl("https://github.com/test/test")
                .setDescription("Коротко")
                .setAuthor("good-user")
                .setTgChatIds(List.of(123L))
                .build();

        assertThat(filterService.shouldProcess(update)).isFalse();
    }

    @Test
    void shouldRejectExcludedAuthor() {
        RawUpdateEvent update = RawUpdateEvent.newBuilder()
                .setId(1L)
                .setUrl("https://github.com/test/test")
                .setDescription("Это очень длинное и полезное сообщение без плохих слов.")
                .setAuthor("bot-user")
                .setTgChatIds(List.of(123L))
                .build();

        assertThat(filterService.shouldProcess(update)).isFalse();
    }

    @Test
    void shouldRejectStopWord() {
        RawUpdateEvent update = RawUpdateEvent.newBuilder()
                .setId(1L)
                .setUrl("https://github.com/test/test")
                .setDescription("Привет! Это очень длинное сообщение, но тут есть spam.")
                .setAuthor("good-user")
                .setTgChatIds(List.of(123L))
                .build();

        assertThat(filterService.shouldProcess(update)).isFalse();
    }
}
