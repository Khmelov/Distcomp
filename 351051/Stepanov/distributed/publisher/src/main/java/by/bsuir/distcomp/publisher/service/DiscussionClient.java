package by.bsuir.distcomp.publisher.service;

import by.bsuir.distcomp.publisher.dto.*;
import by.bsuir.distcomp.publisher.exception.NotFoundException;
import by.bsuir.distcomp.publisher.kafka.NoticeProducer;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.cache.annotation.*;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
@Profile("jpa")
public class DiscussionClient implements NoticeOperations {
    private final RestClient rest = RestClient.create("http://127.0.0.1:24130/api/v1.0/notices");
    private final NoticeProducer kafka;
    private final StoryService stories;

    public DiscussionClient(ObjectProvider<NoticeProducer> producer, StoryService stories) {
        this.kafka = producer.getIfAvailable();
        this.stories = stories;
    }

    @CachePut(value = "notices", key = "#result.id")
    public NoticeResponseTo create(NoticeRequestTo request) {
        stories.findById(request.storyId());
        if (kafka == null) return rest.post().body(request).retrieve().body(NoticeResponseTo.class);
        long id = ThreadLocalRandom.current().nextLong(1, 1L << 52);
        return kafka.request("POST", id, request).get(0);
    }

    @Cacheable(value = "notices", key = "#id")
    public NoticeResponseTo findById(Long id) {
        if (kafka != null) return kafka.request("GET", id, null).get(0);
        try {
            return rest.get().uri("/{id}", id).retrieve().body(NoticeResponseTo.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw new NotFoundException("Notice", id);
        }
    }

    public List<NoticeResponseTo> findAll() {
        if (kafka != null) return kafka.request("LIST", null, null);
        return Arrays.asList(rest.get().retrieve().body(NoticeResponseTo[].class));
    }

    @CachePut(value = "notices", key = "#result.id")
    public NoticeResponseTo update(NoticeRequestTo request) {
        stories.findById(request.storyId());
        if (kafka != null) return kafka.request("PUT", request.id(), request).get(0);
        try {
            return rest.put().body(request).retrieve().body(NoticeResponseTo.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw new NotFoundException("Notice", request.id());
        }
    }

    @CachePut(value = "notices", key = "#id")
    public NoticeResponseTo patch(Long id, NoticeRequestTo request) {
        var old = findById(id);
        return update(new NoticeRequestTo(id, request.storyId() == null ? old.storyId() : request.storyId(),
                request.content() == null ? old.content() : request.content()));
    }

    @CacheEvict(value = "notices", key = "#id")
    public void delete(Long id) {
        if (kafka != null) {
            kafka.request("DELETE", id, null);
            return;
        }
        try {
            rest.delete().uri("/{id}", id).retrieve().toBodilessEntity();
        } catch (HttpClientErrorException.NotFound e) {
            throw new NotFoundException("Notice", id);
        }
    }
}
