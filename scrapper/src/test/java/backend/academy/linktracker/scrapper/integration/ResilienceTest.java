package backend.academy.linktracker.scrapper.integration;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import backend.academy.linktracker.scrapper.client.github.GitHubClient;
import com.github.tomakehurst.wiremock.stubbing.Scenario;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.web.client.HttpClientErrorException;
import org.wiremock.spring.EnableWireMock;

@SpringBootTest
@ActiveProfiles("resilience")
@TestPropertySource(properties = "app.github.url=${wiremock.server.baseUrl}")
@EnableWireMock
public class ResilienceTest extends IntegrationTestBase {

    @Autowired
    private GitHubClient gitHubClient;

    @Autowired
    private CircuitBreakerRegistry circuitBreakerRegistry;

    @BeforeEach
    void setUp() {
        CircuitBreaker cb = circuitBreakerRegistry.circuitBreaker("github-client");
        cb.transitionToClosedState();
    }

    @Test
    void shouldThrowTimeoutExceptionWhenServiceIsSlow() {
        stubFor(get(urlPathEqualTo("/repos/test/test/events"))
                .willReturn(aResponse().withFixedDelay(2000).withStatus(200)));

        assertThrows(Exception.class, () -> gitHubClient.fetchEvents("test", "test"));
    }

    @Test
    void shouldRetryOn500() {
        stubFor(get(urlPathEqualTo("/repos/test/test/events"))
                .inScenario("Retry Scenario")
                .whenScenarioStateIs(Scenario.STARTED)
                .willReturn(aResponse().withStatus(500))
                .willSetStateTo("Second Try"));

        stubFor(get(urlPathEqualTo("/repos/test/test/events"))
                .inScenario("Retry Scenario")
                .whenScenarioStateIs("Second Try")
                .willReturn(aResponse().withStatus(500))
                .willSetStateTo("Third Try"));

        stubFor(get(urlPathEqualTo("/repos/test/test/events"))
                .inScenario("Retry Scenario")
                .whenScenarioStateIs("Third Try")
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("[]")));

        gitHubClient.fetchEvents("test", "test");

        verify(3, getRequestedFor(urlPathEqualTo("/repos/test/test/events")));
    }

    @Test
    void shouldNotRetryOn400() {
        stubFor(get(urlPathEqualTo("/repos/test/test/events"))
                .willReturn(aResponse().withStatus(400)));

        assertThrows(HttpClientErrorException.class, () -> gitHubClient.fetchEvents("test", "test"));

        verify(1, getRequestedFor(urlPathEqualTo("/repos/test/test/events")));
    }

    @Test
    void shouldOpenCircuitBreakerAfterFailures() throws InterruptedException {
        stubFor(get(urlPathEqualTo("/repos/test/test/events"))
                .willReturn(aResponse().withStatus(500)));

        for (int i = 0; i < 3; i++) {
            assertThrows(Exception.class, () -> gitHubClient.fetchEvents("test", "test"));
        }

        CircuitBreaker cb = circuitBreakerRegistry.circuitBreaker("github-client");
        assertThat(cb.getState()).isEqualTo(CircuitBreaker.State.OPEN);

        Thread.sleep(1200);
        assertThat(cb.getState()).isEqualTo(CircuitBreaker.State.HALF_OPEN);
    }

    @Test
    void shouldFailInstantlyWhenCircuitBreakerIsOpen() {
        stubFor(get(urlPathEqualTo("/repos/test/test/events"))
                .willReturn(aResponse().withStatus(500).withFixedDelay(400)));

        for (int i = 0; i < 3; i++) {
            assertThrows(Exception.class, () -> gitHubClient.fetchEvents("test", "test"));
        }

        CircuitBreaker cb = circuitBreakerRegistry.circuitBreaker("github-client");
        assertThat(cb.getState()).isEqualTo(CircuitBreaker.State.OPEN);

        long startTime = System.currentTimeMillis();
        assertThrows(CallNotPermittedException.class, () -> gitHubClient.fetchEvents("test", "test"));
        long duration = System.currentTimeMillis() - startTime;

        assertThat(duration).isLessThan(100);
        verify(3, getRequestedFor(urlPathEqualTo("/repos/test/test/events")));
    }

    @Test
    void shouldTransitionFromHalfOpenToClosedOnSuccess() throws InterruptedException {
        stubFor(get(urlPathEqualTo("/repos/test/test/events"))
                .willReturn(aResponse().withStatus(500)));
        for (int i = 0; i < 3; i++) {
            assertThrows(Exception.class, () -> gitHubClient.fetchEvents("test", "test"));
        }

        CircuitBreaker cb = circuitBreakerRegistry.circuitBreaker("github-client");

        Thread.sleep(1200);
        assertThat(cb.getState()).isEqualTo(CircuitBreaker.State.HALF_OPEN);

        stubFor(get(urlPathEqualTo("/repos/test/test/events"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("[]")));

        gitHubClient.fetchEvents("test", "test");
        gitHubClient.fetchEvents("test", "test");

        assertThat(cb.getState()).isEqualTo(CircuitBreaker.State.CLOSED);
    }

    @Test
    void shouldTransitionFromHalfOpenToOpenOnFailure() throws InterruptedException {
        stubFor(get(urlPathEqualTo("/repos/test/test/events"))
                .willReturn(aResponse().withStatus(500)));
        for (int i = 0; i < 3; i++) {
            assertThrows(Exception.class, () -> gitHubClient.fetchEvents("test", "test"));
        }

        CircuitBreaker cb = circuitBreakerRegistry.circuitBreaker("github-client");

        Thread.sleep(1200);
        assertThat(cb.getState()).isEqualTo(CircuitBreaker.State.HALF_OPEN);

        for (int i = 0; i < 2; i++) {
            assertThrows(Exception.class, () -> gitHubClient.fetchEvents("test", "test"));
        }

        assertThat(cb.getState()).isEqualTo(CircuitBreaker.State.OPEN);
    }
}
