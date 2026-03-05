package backend.academy.linktracker.scrapper.model;

import java.util.List;

public record LinkSubscription(List<String> tags, List<String> filters) {}
