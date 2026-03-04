package backend.academy.linktracker.scrapper.dto;

import org.hibernate.validator.constraints.URL;
import java.util.List;

public record LinkResponse(long id, @URL String url, List<String> tags, List<String> filters) {}
