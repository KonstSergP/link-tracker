package backend.academy.linktracker.scrapper.dto.link;

import jakarta.validation.constraints.NotBlank;
import org.hibernate.validator.constraints.URL;

public record RemoveLinkRequest(@NotBlank @URL String link) {}
