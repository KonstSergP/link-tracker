package backend.academy.linktracker.bot.validation;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class LinkValidationService {
    private final List<LinkValidator> validators;

    public LinkValidationService(List<LinkValidator> validators) {
        this.validators = validators;
    }

    public boolean isValid(String url) {
        try {
            URI uri = new URI(url);
            if (uri.getHost() == null || uri.getPath() == null) {
                return false;
            }
            return validators.stream().anyMatch(validator -> validator.supports(uri));
        } catch (URISyntaxException e) {
            return false;
        }
    }
}
