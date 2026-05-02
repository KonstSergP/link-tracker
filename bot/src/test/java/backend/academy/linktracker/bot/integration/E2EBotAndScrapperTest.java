package backend.academy.linktracker.bot.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.MediaType.APPLICATION_JSON;

import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.testcontainers.junit.jupiter.Testcontainers;

@Slf4j
@Testcontainers
public class E2EBotAndScrapperTest extends E2ETestBase {

    @Test
    void testScrapperEndpoints() {
        String scrapperUrl = "http://localhost:" + scrapper.getMappedPort(8081);
        RestClient scrapperClient = RestClient.create(scrapperUrl);

        scrapperClient.post().uri("/tg-chat/1").retrieve().toBodilessEntity();

        scrapperClient
                .post()
                .uri("/links")
                .header("Tg-Chat-Id", "1")
                .contentType(APPLICATION_JSON)
                .body("""
                    {
                      "link": "https://github.com/test/repo",
                      "tags": ["java", "spring"]
                    }
                    """)
                .retrieve()
                .toBodilessEntity();

        String response = scrapperClient
                .method(GET)
                .uri("/links")
                .header("Tg-Chat-Id", "1")
                .retrieve()
                .body(String.class);

        assertThat(response).contains("https://github.com/test/repo");
        assertThat(response).contains("java");
    }
}
