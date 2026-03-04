package backend.academy.linktracker.bot.dto;

import java.util.List;

public record Link(String url, List<String> tags, List<String> filters) {}
