package backend.academy.linktracker.scrapper.mapper;

import java.util.List;

public record LinkSubscription(List<String> tags, List<String> filters) {}
