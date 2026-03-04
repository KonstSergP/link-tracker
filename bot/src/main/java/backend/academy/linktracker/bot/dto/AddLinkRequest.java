package backend.academy.linktracker.bot.dto;

import org.hibernate.validator.constraints.URL;

import java.util.List;

public record AddLinkRequest(@URL String link, List<String> tags, List<String> filters) {}
