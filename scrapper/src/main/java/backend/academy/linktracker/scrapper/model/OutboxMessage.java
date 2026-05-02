package backend.academy.linktracker.scrapper.model;

public record OutboxMessage(Long id, String payload) {}
