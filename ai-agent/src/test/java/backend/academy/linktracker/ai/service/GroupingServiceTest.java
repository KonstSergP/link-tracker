package backend.academy.linktracker.ai.service;

import backend.academy.linktracker.ProcessedUpdateEvent;
import backend.academy.linktracker.ai.properties.KafkaProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import static backend.academy.linktracker.ai.model.Priority.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GroupingServiceTest {

    @Mock
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Mock
    private KafkaProperties kafkaProperties;

    @Captor
    private ArgumentCaptor<ProcessedUpdateEvent> eventCaptor;

    private GroupingService groupingService;

    @BeforeEach
    void setUp() {
        when(kafkaProperties.getTopicOut()).thenReturn("output-topic");
        when(kafkaTemplate.send(any(String.class), any(String.class), any()))
                .thenReturn(CompletableFuture.completedFuture(null));

        groupingService = new GroupingService(kafkaTemplate, kafkaProperties);
    }

    @Test
    void shouldSendSingleUpdateAsIs() {
        groupingService.addUpdate(1L, "http://url", "Описание 1", MEDIUM, List.of(111L));
        groupingService.flush();

        verify(kafkaTemplate, times(1)).send(eq("output-topic"), eq("1"), eventCaptor.capture());
        ProcessedUpdateEvent event = eventCaptor.getValue();

        assertThat(event.getDescription().toString()).isEqualTo("Описание 1");
        assertThat(event.getPriority().toString()).isEqualTo("MEDIUM");
        assertThat(event.getTgChatIds()).contains(111L);
    }

    @Test
    void shouldGroupMultipleUpdates() {
        groupingService.addUpdate(1L, "http://url1", "Первое описание", LOW, List.of(111L));
        groupingService.addUpdate(2L, "http://url2", "Второе описание", HIGH, List.of(111L));
        groupingService.addUpdate(3L, "http://url3", "Третье описание", MEDIUM, List.of(111L));

        groupingService.flush();

        verify(kafkaTemplate, times(1)).send(eq("output-topic"), eq("1"), eventCaptor.capture());
        ProcessedUpdateEvent event = eventCaptor.getValue();

        String expectedDescription = "1. Первое описание\n2. Второе описание\n3. Третье описание";
        assertThat(event.getDescription().toString()).isEqualTo(expectedDescription);
        assertThat(event.getPriority().toString()).isEqualTo("HIGH");
        assertThat(event.getTgChatIds()).contains(111L);
    }
}
