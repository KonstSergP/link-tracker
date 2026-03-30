package backend.academy.linktracker.bot.integration;

import backend.academy.linktracker.bot.BotApplication;
import org.springframework.boot.SpringApplication;

public class TestBotApplication {

    public static void main(String[] args) {
        SpringApplication.from(BotApplication::main)
                .with(IntegrationTestBase.class)
                .run(args);
    }
}
