package backend.academy.linktracker.bot.dto.link;

import org.hibernate.validator.constraints.URL;

public record RemoveLinkRequest(@URL String link) {}
