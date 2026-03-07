package backend.academy.linktracker.scrapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import backend.academy.linktracker.scrapper.utils.UrlParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class UrlParserTest {

    private final UrlParser parser = new UrlParser();

    @ParameterizedTest
    @CsvSource({
        "https://github.com/owner/repo, owner, repo",
        "https://github.com/octocat/Hello-World, octocat, Hello-World",
        "https://github.com/owner/repo/, owner, repo",
        "https://github.com/owner/repo#readme, owner, repo",
        "https://github.com/owner/repo?tab=repositories, owner, repo"
    })
    void parseGitHubUrl_validUrls(String url, String expectedOwner, String expectedRepo) {
        var result = parser.parseGitHubUrl(url);
        assertThat(result).isNotNull();
        assertThat(result.owner()).isEqualTo(expectedOwner);
        assertThat(result.repo()).isEqualTo(expectedRepo);
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "https://github.com/owner",
                "https://github.com/owner/repo/extra",
                "https://gitlab.com/owner/repo",
                "https://github.com/owner/repo/issues",
                "http://github.com/owner/repo",
                "github.com/owner/repo",
                "https://github.com/",
                "https://github.com",
                "https://github.com//repo",
                "https://github.com/owner//repo"
            })
    void parseGitHubUrl_invalidUrls(String url) {
        assertThat(parser.parseGitHubUrl(url)).isNull();
    }

    @Test
    void parseGitHubUrl_nullOrEmpty() {
        assertThatThrownBy(() -> parser.parseGitHubUrl(null)).isInstanceOf(NullPointerException.class);
        assertThat(parser.parseGitHubUrl("")).isNull();
    }

    @ParameterizedTest
    @CsvSource({
        "https://stackoverflow.com/questions/12345, 12345",
        "https://stackoverflow.com/questions/12345/, 12345",
        "https://stackoverflow.com/questions/12345/some-title, 12345",
        "https://stackoverflow.com/questions/12345/some-title?foo=bar, 12345",
        "https://stackoverflow.com/questions/12345/with/more/segments, 12345"
    })
    void parseStackOverflowUrl_validUrls(String url, long expectedId) {
        var result = parser.parseStackOverflowUrl(url);
        assertThat(result).isNotNull();
        assertThat(result.questionId()).isEqualTo(expectedId);
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "https://stackoverflow.com/questions/abc",
                "https://stackoverflow.com/questions/",
                "https://stackoverflow.com/questions",
                "https://stackoverflow.com/12345",
                "https://stackexchange.com/questions/12345",
                "http://stackoverflow.com/questions/12345",
                "stackoverflow.com/questions/12345",
                "https://stackoverflow.com/Questions/12345"
            })
    void parseStackOverflowUrl_invalidUrls(String url) {
        assertThat(parser.parseStackOverflowUrl(url)).isNull();
    }

    @Test
    void parseStackOverflowUrl_nullOrEmpty() {
        assertThatThrownBy(() -> parser.parseStackOverflowUrl(null)).isInstanceOf(NullPointerException.class);
        assertThat(parser.parseStackOverflowUrl("")).isNull();
    }
}
