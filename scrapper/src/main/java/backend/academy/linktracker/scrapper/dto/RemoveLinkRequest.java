package backend.academy.linktracker.scrapper.dto;

import org.hibernate.validator.constraints.URL;

public record RemoveLinkRequest(@URL String link) {}
