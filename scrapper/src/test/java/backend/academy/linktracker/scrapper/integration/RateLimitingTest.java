package backend.academy.linktracker.scrapper.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("resilience")
public class RateLimitingTest extends IntegrationTestBase {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldReturn429WhenRateLimitExceeded() throws Exception {
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(get("/links").header("Tg-Chat-Id", "1")).andExpect(status().is4xxClientError());
        }
        mockMvc.perform(get("/links").header("Tg-Chat-Id", "1")).andExpect(status().isTooManyRequests());
    }
}
