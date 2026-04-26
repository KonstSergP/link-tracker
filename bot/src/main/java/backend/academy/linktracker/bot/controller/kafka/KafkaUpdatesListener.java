package backend.academy.linktracker.bot.controller.kafka;

import backend.academy.linktracker.bot.dto.link.LinkUpdateRequest;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.request.SendMessage;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@ConditionalOnProperty(prefix = "app.scrapper", name = "api-type", havingValue = "kafka")
@RequiredArgsConstructor
public class KafkaUpdatesListener {

    private final TelegramBot bot;

    @KafkaListener(topics = "${app.kafka.topic}")
    public void listen(@Payload @Valid LinkUpdateRequest update) {
        log.info("Получено обновление из Kafka для ссылки ID={}: {}", update.id(), update.url());

        for (long chatId : update.tgChatIds()) {
            var sendMessage = new SendMessage(chatId, update.description());
            bot.execute(sendMessage);
        }
    }
}
