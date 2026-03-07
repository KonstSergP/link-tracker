package backend.academy.linktracker.bot.validation;

import java.net.URI;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class GitHubLinkValidator implements LinkValidator {
    private static final String GITHUB_HOST = "github.com";
    private static final Pattern GITHUB_PATH_PATTERN = Pattern.compile("^/[^/]+/[^/]+(/?|#.*|\\?.*)$");

    @Override
    public boolean supports(URI uri) {
        return GITHUB_HOST.equalsIgnoreCase(uri.getHost())
                && GITHUB_PATH_PATTERN.matcher(uri.getPath()).matches();
    }
}
