package backend.academy.linktracker.bot;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.bot.validation.GitHubLinkValidator;
import backend.academy.linktracker.bot.validation.LinkValidationService;
import backend.academy.linktracker.bot.validation.StackOverflowLinkValidator;
import java.net.URI;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class LinkValidationTest {

    @ParameterizedTest
    @CsvSource({
        "https://github.com/user/repo",
        "https://github.com/user/repo/",
        "http://github.com/user/repo",
        "https://github.com/user/repo/",
        "https://github.com/user/repo?query=1",
        "https://github.com/user/repo#fragment"
    })
    void gitHubValidator_shouldSupportValidLinks(String url) throws Exception {
        GitHubLinkValidator validator = new GitHubLinkValidator();
        assertThat(validator.supports(new URI(url))).isTrue();
    }

    @ParameterizedTest
    @CsvSource({
        "https://github.com/user",
        "https://github.com/user/repo/extra",
        "https://github.com/",
        "https://github.com",
        "https://gitlab.com/user/repo",
        "https://github.com/user/repo/issues",
        "https://github.com//repo",
        "https://github.com/user//repo",
        "github.com/user/repo",
    })
    void gitHubValidator_shouldRejectInvalidLinks(String url) throws Exception {
        GitHubLinkValidator validator = new GitHubLinkValidator();
        assertThat(validator.supports(new URI(url))).isFalse();
    }

    @ParameterizedTest
    @CsvSource({
        "https://stackoverflow.com/questions/12345",
        "https://stackoverflow.com/questions/12345/",
        "https://stackoverflow.com/questions/12345/some-title",
        "https://stackoverflow.com/questions/12345/some-title?foo=bar",
        "http://stackoverflow.com/questions/12345",
        "https://STACKOVERFLOW.com/questions/12345",
        "https://stackoverflow.com/questions/12345#fragment"
    })
    void stackOverflowValidator_shouldSupportValidLinks(String url) throws Exception {
        StackOverflowLinkValidator validator = new StackOverflowLinkValidator();
        assertThat(validator.supports(new URI(url))).isTrue();
    }

    @ParameterizedTest
    @CsvSource({
        "https://stackoverflow.com/questions/abc",
        "https://stackoverflow.com/questions/",
        "https://stackoverflow.com/questions",
        "https://stackoverflow.com/12345",
        "https://stackoverflow.com/users/12345",
        "https://stackexchange.com/questions/12345",
        "https://stackoverflow.com/Questions/12345",
    })
    void stackOverflowValidator_shouldRejectInvalidLinks(String url) throws Exception {
        StackOverflowLinkValidator validator = new StackOverflowLinkValidator();
        assertThat(validator.supports(new URI(url))).isFalse();
    }

    @Test
    void service_shouldReturnTrueForSupportedLinks() {
        LinkValidationService service =
                new LinkValidationService(List.of(new GitHubLinkValidator(), new StackOverflowLinkValidator()));

        assertThat(service.isValid("https://github.com/user/repo")).isTrue();
        assertThat(service.isValid("https://stackoverflow.com/questions/12345")).isTrue();
        assertThat(service.isValid("https://github.com/user/repo/")).isTrue();
        assertThat(service.isValid("https://stackoverflow.com/questions/12345/some-title"))
                .isTrue();
    }

    @Test
    void service_shouldReturnFalseForUnsupportedLinks() {
        LinkValidationService service =
                new LinkValidationService(List.of(new GitHubLinkValidator(), new StackOverflowLinkValidator()));

        assertThat(service.isValid("https://example.com")).isFalse();
        assertThat(service.isValid("https://github.com/user")).isFalse();
        assertThat(service.isValid("not a url")).isFalse();
        assertThat(service.isValid("")).isFalse();
        assertThat(service.isValid("http://")).isFalse();
    }
}
