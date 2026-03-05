package backend.academy.linktracker.bot.validation;

import java.net.URI;

public interface LinkValidator {

    boolean supports(URI uri);
}
