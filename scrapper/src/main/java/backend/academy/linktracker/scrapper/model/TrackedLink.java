package backend.academy.linktracker.scrapper.model;

import java.time.LocalDateTime;

public record TrackedLink(Long id, String url, LocalDateTime lastUpdate, LocalDateTime lastCheck) {}
