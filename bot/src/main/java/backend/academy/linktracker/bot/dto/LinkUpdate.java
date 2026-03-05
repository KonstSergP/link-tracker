package backend.academy.linktracker.bot.dto;

import org.hibernate.validator.constraints.URL;
import java.util.List;

public record LinkUpdate(long id, @URL String url, String description, List<Long> tgChatIds) {}
