package backend.academy.linktracker.bot.dto.link;

import java.util.List;
import org.hibernate.validator.constraints.URL;

public record LinkUpdateRequest(long id, @URL String url, String description, String author, List<Long> tgChatIds) {}
