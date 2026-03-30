package backend.academy.linktracker.bot.client.http;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.NOT_FOUND;

import backend.academy.linktracker.bot.client.ScrapperClient;
import backend.academy.linktracker.bot.dto.common.ApiErrorResponse;
import backend.academy.linktracker.bot.dto.link.LinkResponse;
import backend.academy.linktracker.bot.dto.link.ListLinksResponse;
import backend.academy.linktracker.bot.dto.link.RemoveLinkRequest;
import backend.academy.linktracker.bot.exception.ChatAlreadyExistsException;
import backend.academy.linktracker.bot.exception.ChatNotExistException;
import backend.academy.linktracker.bot.exception.InvalidRequestParametersException;
import backend.academy.linktracker.bot.exception.LinkAlreadyExistsException;
import backend.academy.linktracker.bot.exception.LinkNotExistException;
import backend.academy.linktracker.bot.mapper.LinkMapper;
import backend.academy.linktracker.bot.model.Link;
import java.util.List;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.scrapper", name = "client-type", havingValue = "http", matchIfMissing = true)
public class HttpScrapperClient implements ScrapperClient {

    private final RestClient restClient;
    private final LinkMapper mapper;

    public void registerChat(long chatId) {
        execute(() -> restClient.post().uri("/tg-chat/{id}", chatId).retrieve().toBodilessEntity());
    }

    public void removeChat(long chatId) {
        execute(() ->
                restClient.delete().uri("/tg-chat/{id}", chatId).retrieve().toBodilessEntity());
    }

    public List<Link> getLinks(long chatId) {
        ListLinksResponse response = execute(() -> restClient
                .method(HttpMethod.GET)
                .uri("/links")
                .header("Tg-Chat-Id", String.valueOf(chatId))
                .retrieve()
                .body(ListLinksResponse.class));
        return response.links().stream().map(mapper::fromLinkResponse).toList();
    }

    public void addLink(long chatId, Link link) {
        execute(() -> restClient
                .post()
                .uri("/links")
                .header("Tg-Chat-Id", String.valueOf(chatId))
                .body(mapper.toAddLinkRequest(link))
                .retrieve()
                .body(LinkResponse.class));
    }

    public void removeLink(long chatId, String url) {
        execute(() -> restClient
                .method(HttpMethod.DELETE)
                .uri("/links")
                .header("Tg-Chat-Id", String.valueOf(chatId))
                .body(new RemoveLinkRequest(url))
                .retrieve()
                .body(LinkResponse.class));
    }

    private <T> T execute(Supplier<T> request) {
        try {
            return request.get();
        } catch (HttpClientErrorException e) {
            var response = e.getResponseBodyAs(ApiErrorResponse.class);
            if (response == null || response.exceptionName() == null) throw e;
            switch (e.getStatusCode()) {
                case CONFLICT -> {
                    if (response.exceptionName().contains("Chat")) throw new ChatAlreadyExistsException();
                    else throw new LinkAlreadyExistsException();
                }
                case NOT_FOUND -> {
                    if (response.exceptionName().contains("Chat")) throw new ChatNotExistException();
                    else throw new LinkNotExistException();
                }
                case BAD_REQUEST -> throw new InvalidRequestParametersException();
                default -> throw e;
            }
        }
    }
}
