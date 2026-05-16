package backend.academy.linktracker.bot.controller.kafka;

import backend.academy.linktracker.ProcessedUpdateEvent;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.request.SendMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class KafkaUpdatesListener {

    private final TelegramBot bot;

    @KafkaListener(topics = "${app.kafka.topic}")
    public void listen(ProcessedUpdateEvent update) {
        log.info("Получено обновление из Kafka для ссылки ID={}: {}", update.getId(), update.getUrl());

        for (long chatId : update.getTgChatIds()) {
            var sendMessage = new SendMessage(chatId, update.getDescription().toString());
            bot.execute(sendMessage);
        }
    }
}
