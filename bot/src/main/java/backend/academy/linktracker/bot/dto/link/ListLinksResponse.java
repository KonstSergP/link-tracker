package backend.academy.linktracker.bot.dto.link;

import java.util.List;

public record ListLinksResponse(List<LinkResponse> links, int size) {}
