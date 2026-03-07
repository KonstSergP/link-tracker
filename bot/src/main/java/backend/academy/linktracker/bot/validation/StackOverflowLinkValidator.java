package backend.academy.linktracker.bot.validation;

import java.net.URI;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class StackOverflowLinkValidator implements LinkValidator {
    private static final String STACKOVERFLOW_HOST = "stackoverflow.com";
    private static final Pattern STACKOVERFLOW_PATH_PATTERN = Pattern.compile("^/questions/\\d+($|([/#?]).*)");

    @Override
    public boolean supports(URI uri) {
        return STACKOVERFLOW_HOST.equalsIgnoreCase(uri.getHost())
                && STACKOVERFLOW_PATH_PATTERN.matcher(uri.getPath()).matches();
    }
}
