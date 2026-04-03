package backend.academy.linktracker.scrapper.utils;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import backend.academy.linktracker.scrapper.model.GitHubRepoInfo;
import backend.academy.linktracker.scrapper.model.StackOverflowQuestionInfo;
import org.springframework.stereotype.Component;

@Component
public class UrlParser {

    // https://github.com/owner/repo
    private static final Pattern GITHUB_PATTERN =
            Pattern.compile("https://github.com/([^/]+)/([^/#?]+)(/?|#.*|\\?.*)$");

    // https://stackoverflow.com/questions/12345/some-title
    private static final Pattern STACKOVERFLOW_PATTERN =
            Pattern.compile("https://stackoverflow.com/questions/(\\d+)($|/.*)");

    public GitHubRepoInfo parseGitHubUrl(String url) {
        Matcher matcher = GITHUB_PATTERN.matcher(url);
        if (matcher.matches()) {
            return new GitHubRepoInfo(matcher.group(1), matcher.group(2));
        }
        return null;
    }

    public StackOverflowQuestionInfo parseStackOverflowUrl(String url) {
        Matcher matcher = STACKOVERFLOW_PATTERN.matcher(url);
        if (matcher.matches()) {
            return new StackOverflowQuestionInfo(Long.parseLong(matcher.group(1)));
        }
        return null;
    }
}
