package backend.academy.linktracker.scrapper.dto;

import java.util.List;
import org.hibernate.validator.constraints.URL;

public record AddLinkRequest(@URL String link, List<String> tags, List<String> filters) {}
