package backend.academy.linktracker.scrapper.dto.link;

import java.util.List;

public record LinkUpdateRequest(long id, String url, String description, String author, List<Long> tgChatIds) {}
