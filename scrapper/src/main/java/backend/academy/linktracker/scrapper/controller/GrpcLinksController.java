package backend.academy.linktracker.scrapper.controller;

import backend.academy.linktracker.grpc.AddLinkRequest;
import backend.academy.linktracker.grpc.ChatId;
import backend.academy.linktracker.grpc.LinkResponse;
import backend.academy.linktracker.grpc.ListLinksResponse;
import backend.academy.linktracker.grpc.RemoveLinkRequest;
import backend.academy.linktracker.grpc.ScrapperLinkServiceGrpc;
import backend.academy.linktracker.scrapper.exception.ChatNotExistException;
import backend.academy.linktracker.scrapper.exception.LinkAlreadyExistsException;
import backend.academy.linktracker.scrapper.exception.LinkNotExistException;
import backend.academy.linktracker.scrapper.mapper.LinkMapper;
import backend.academy.linktracker.scrapper.model.Link;
import backend.academy.linktracker.scrapper.repository.ChatRepository;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import io.grpc.stub.StreamObserver;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.grpc.server.service.GrpcService;

@GrpcService
@ConditionalOnProperty(prefix = "app.bot", name = "client-type", havingValue = "grpc")
@RequiredArgsConstructor
public class GrpcLinksController extends ScrapperLinkServiceGrpc.ScrapperLinkServiceImplBase {

    private final LinkRepository linksRepository;
    private final ChatRepository chatRepository;
    private final LinkMapper linkMapper;

    @Override
    public void getLinks(ChatId request, StreamObserver<ListLinksResponse> responseObserver) {
        if (!chatRepository.isChatRegistered(request.getChatId())) throw new ChatNotExistException();

        List<Link> links = linksRepository.getLinksByChatId(request.getChatId(), 1000, 0);
        List<LinkResponse> responses = links.stream()
                .map(l -> LinkResponse.newBuilder()
                        .setChatId(request.getChatId())
                        .setUrl(l.url())
                        .addAllTags(l.tags())
                        .addAllFilters(l.filters())
                        .build())
                .toList();
        responseObserver.onNext(ListLinksResponse.newBuilder()
                .addAllLinks(responses)
                .setSize(responses.size())
                .build());
        responseObserver.onCompleted();
    }

    @Override
    public void addLink(AddLinkRequest request, StreamObserver<LinkResponse> responseObserver) {
        if (!chatRepository.isChatRegistered(request.getChatId())) throw new ChatNotExistException();
        if (linksRepository.existsByChatIdAndUrl(request.getChatId(), request.getUrl()))
            throw new LinkAlreadyExistsException();

        Link link = new Link(request.getUrl(), request.getTagsList(), request.getFiltersList());
        linksRepository.addLinkToChat(request.getChatId(), link);

        responseObserver.onNext(LinkResponse.newBuilder()
                .setChatId(request.getChatId())
                .setUrl(link.url())
                .addAllTags(link.tags())
                .addAllFilters(link.filters())
                .build());
        responseObserver.onCompleted();
    }

    @Override
    public void removeLink(RemoveLinkRequest request, StreamObserver<LinkResponse> responseObserver) {
        if (!chatRepository.isChatRegistered(request.getChatId())) throw new ChatNotExistException();

        Link link = linksRepository
                .removeByChatIdAndUrl(request.getChatId(), request.getLink())
                .orElseThrow(LinkNotExistException::new);

        responseObserver.onNext(LinkResponse.newBuilder()
                .setChatId(request.getChatId())
                .setUrl(link.url())
                .addAllTags(link.tags())
                .addAllFilters(link.filters())
                .build());
        responseObserver.onCompleted();
    }
}
