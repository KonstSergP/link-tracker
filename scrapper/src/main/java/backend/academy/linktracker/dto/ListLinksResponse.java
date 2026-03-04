package backend.academy.linktracker.dto;

import java.util.List;

public record ListLinksResponse(List<LinkResponse> links, int size) {}
