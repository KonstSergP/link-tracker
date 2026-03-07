package backend.academy.linktracker.bot.dto;

import java.util.List;
import org.hibernate.validator.constraints.URL;

public record LinkUpdate(long id, @URL String url, String description, List<Long> tgChatIds) {}
