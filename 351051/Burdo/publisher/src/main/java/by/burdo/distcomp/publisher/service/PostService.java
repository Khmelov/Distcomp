package by.burdo.distcomp.publisher.service;

import by.burdo.distcomp.publisher.client.DiscussionClient;
import by.burdo.distcomp.publisher.dto.request.PostRequestTo;
import by.burdo.distcomp.publisher.dto.response.PostResponseTo;
import by.burdo.distcomp.publisher.exception.ReferenceNotFoundException;
import by.burdo.distcomp.publisher.repository.NewsRepository;
import by.burdo.distcomp.publisher.repository.PostIdGenerator;
import by.burdo.distcomp.publisher.cache.CacheEvictor;
import by.burdo.distcomp.publisher.cache.CacheNames;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Service
@Validated
public class PostService {

    /**
     * A post still waiting for moderation is not cached: its state changes as soon as discussion processes it.
     */
    private static final String PENDING_RESULT =
            "#result.state() == T(by.burdo.distcomp.publisher.dto.response.PostState).PENDING";

    private final DiscussionClient discussionClient;
    private final NewsRepository newsRepository;
    private final PostIdGenerator postIdGenerator;
    private final CacheEvictor cacheEvictor;

    public PostService(DiscussionClient discussionClient, NewsRepository newsRepository,
                       PostIdGenerator postIdGenerator, CacheEvictor cacheEvictor) {
        this.discussionClient = discussionClient;
        this.newsRepository = newsRepository;
        this.postIdGenerator = postIdGenerator;
        this.cacheEvictor = cacheEvictor;
    }

    public List<PostResponseTo> findAll() {
        return discussionClient.findAll();
    }

    @Cacheable(cacheNames = CacheNames.POSTS, key = "#id", unless = PENDING_RESULT)
    public PostResponseTo findById(Long id) {
        return discussionClient.findById(id);
    }

    @CachePut(cacheNames = CacheNames.POSTS, key = "#result.id()", unless = PENDING_RESULT)
    public PostResponseTo create(@NotNull @Valid PostRequestTo request) {
        ensureNewsExists(request.newsId());
        return discussionClient.create(postIdGenerator.nextId(), request);
    }

    @CachePut(cacheNames = CacheNames.POSTS, key = "#id", unless = PENDING_RESULT)
    public PostResponseTo update(@NotNull Long id, @NotNull @Valid PostRequestTo request) {
        ensureNewsExists(request.newsId());
        return discussionClient.update(id, request);
    }

    @CacheEvict(cacheNames = CacheNames.POSTS, key = "#id", beforeInvocation = true)
    public void delete(Long id) {
        discussionClient.delete(id);
    }

    public List<PostResponseTo> findByNewsId(Long newsId) {
        return discussionClient.findByNewsId(newsId);
    }

    public void deleteByNewsId(Long newsId) {
        List<Long> ids = discussionClient.findByNewsId(newsId).stream().map(PostResponseTo::id).toList();
        discussionClient.deleteByNewsId(newsId);
        cacheEvictor.evictAll(CacheNames.POSTS, ids);
    }

    private void ensureNewsExists(Long newsId) {
        if (!newsRepository.existsById(newsId)) {
            throw new ReferenceNotFoundException(NewsService.ENTITY_NAME, newsId);
        }
    }
}
