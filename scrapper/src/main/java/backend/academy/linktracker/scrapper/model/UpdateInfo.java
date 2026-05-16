package backend.academy.linktracker.scrapper.model;

import java.time.LocalDateTime;

public record UpdateInfo(LocalDateTime newUpdateTime, String description, String author) {}
