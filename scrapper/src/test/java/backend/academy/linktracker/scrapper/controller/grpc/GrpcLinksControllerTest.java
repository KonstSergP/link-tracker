package backend.academy.linktracker.scrapper.controller.grpc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.grpc.*;
import backend.academy.linktracker.scrapper.model.Link;
import backend.academy.linktracker.scrapper.service.LinkService;
import io.grpc.stub.StreamObserver;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GrpcLinksControllerTest {

    @Mock
    private LinkService linkService;

    @Mock
    private StreamObserver<ListLinksResponse> listObserver;

    @Mock
    private StreamObserver<LinkResponse> linkObserver;

    @InjectMocks
    private GrpcLinksController linksController;

    @Captor
    private ArgumentCaptor<ListLinksResponse> listCaptor;

    @Test
    void getLinks_shouldReturnMappedList() {
        long chatId = 1L;
        List<Link> mockLinks = List.of(new Link("https://github.com", List.of("tag1"), List.of()));
        when(linkService.getLinks(chatId, 100, 0)).thenReturn(mockLinks);

        ChatId request = ChatId.newBuilder().setChatId(chatId).build();

        linksController.getLinks(request, listObserver);

        verify(listObserver).onNext(listCaptor.capture());
        ListLinksResponse response = listCaptor.getValue();

        Assertions.assertEquals(1, response.getSize());
        Assertions.assertEquals("https://github.com", response.getLinks(0).getUrl());
        verify(listObserver).onCompleted();
    }

    @Test
    void addLink_shouldCallServiceAndReturnLinkResponse() {
        long chatId = 1L;
        AddLinkRequest request = AddLinkRequest.newBuilder()
                .setChatId(chatId)
                .setUrl("https://test.com")
                .addTags("tag1")
                .build();

        Link savedLink = new Link("https://test.com", List.of("tag1"), List.of());
        when(linkService.addLink(eq(chatId), any(Link.class))).thenReturn(savedLink);

        linksController.addLink(request, linkObserver);

        verify(linkService).addLink(eq(chatId), any(Link.class));
        verify(linkObserver).onNext(any(LinkResponse.class));
        verify(linkObserver).onCompleted();
    }

    @Test
    void removeLink_shouldCallServiceAndReturnLinkResponse() {
        long chatId = 1L;
        String url = "https://example.com";
        RemoveLinkRequest request =
                RemoveLinkRequest.newBuilder().setChatId(chatId).setLink(url).build();
        Link deletedLink = new Link(url, List.of("tag1", "tag2"), List.of("filter1"));
        when(linkService.removeLink(chatId, url)).thenReturn(deletedLink);

        linksController.removeLink(request, linkObserver);

        verify(linkService).removeLink(chatId, url);
        ArgumentCaptor<LinkResponse> responseCaptor = ArgumentCaptor.forClass(LinkResponse.class);
        verify(linkObserver).onNext(responseCaptor.capture());
        LinkResponse response = responseCaptor.getValue();

        Assertions.assertEquals(chatId, response.getChatId());
        Assertions.assertEquals(url, response.getUrl());

        Assertions.assertEquals(2, response.getTagsCount());
        Assertions.assertEquals("tag1", response.getTags(0));
        Assertions.assertEquals("tag2", response.getTags(1));

        Assertions.assertEquals(1, response.getFiltersCount());
        Assertions.assertEquals("filter1", response.getFilters(0));

        verify(linkObserver).onCompleted();
    }
}
