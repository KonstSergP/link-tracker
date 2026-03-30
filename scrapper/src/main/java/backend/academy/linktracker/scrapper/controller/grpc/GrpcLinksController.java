package backend.academy.linktracker.scrapper.controller.grpc;

import backend.academy.linktracker.grpc.*;
import backend.academy.linktracker.scrapper.model.Link;
import backend.academy.linktracker.scrapper.service.LinkService;
import io.grpc.stub.StreamObserver;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.grpc.server.service.GrpcService;

@GrpcService
@ConditionalOnProperty(prefix = "app.bot", name = "client-type", havingValue = "grpc")
@RequiredArgsConstructor
public class GrpcLinksController extends ScrapperLinkServiceGrpc.ScrapperLinkServiceImplBase {

    private final LinkService linkService;

    @Override
    public void getLinks(ChatId request, StreamObserver<ListLinksResponse> responseObserver) {
        List<Link> links = linkService.getLinks(request.getChatId(), 100, 0);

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
        Link linkToAdd = new Link(request.getUrl(), request.getTagsList(), request.getFiltersList());
        Link saved = linkService.addLink(request.getChatId(), linkToAdd);

        responseObserver.onNext(LinkResponse.newBuilder()
                .setChatId(request.getChatId())
                .setUrl(saved.url())
                .addAllTags(saved.tags())
                .addAllFilters(saved.filters())
                .build());
        responseObserver.onCompleted();
    }

    @Override
    public void removeLink(RemoveLinkRequest request, StreamObserver<LinkResponse> responseObserver) {
        Link deleted = linkService.removeLink(request.getChatId(), request.getLink());

        responseObserver.onNext(LinkResponse.newBuilder()
                .setChatId(request.getChatId())
                .setUrl(deleted.url())
                .addAllTags(deleted.tags())
                .addAllFilters(deleted.filters())
                .build());
        responseObserver.onCompleted();
    }
}
