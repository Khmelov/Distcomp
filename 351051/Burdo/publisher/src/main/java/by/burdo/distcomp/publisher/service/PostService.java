package by.burdo.distcomp.publisher.service;

import by.burdo.distcomp.publisher.client.DiscussionClient;
import by.burdo.distcomp.publisher.dto.request.PostRequestTo;
import by.burdo.distcomp.publisher.dto.response.PostResponseTo;
import by.burdo.distcomp.publisher.exception.ReferenceNotFoundException;
import by.burdo.distcomp.publisher.repository.NewsRepository;
import by.burdo.distcomp.publisher.repository.PostIdGenerator;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Service
@Validated
public class PostService {

    private final DiscussionClient discussionClient;
    private final NewsRepository newsRepository;
    private final PostIdGenerator postIdGenerator;

    public PostService(DiscussionClient discussionClient, NewsRepository newsRepository,
                       PostIdGenerator postIdGenerator) {
        this.discussionClient = discussionClient;
        this.newsRepository = newsRepository;
        this.postIdGenerator = postIdGenerator;
    }

    public List<PostResponseTo> findAll() {
        return discussionClient.findAll();
    }

    public PostResponseTo findById(Long id) {
        return discussionClient.findById(id);
    }

    public PostResponseTo create(@NotNull @Valid PostRequestTo request) {
        ensureNewsExists(request.newsId());
        return discussionClient.create(postIdGenerator.nextId(), request);
    }

    public PostResponseTo update(@NotNull Long id, @NotNull @Valid PostRequestTo request) {
        ensureNewsExists(request.newsId());
        return discussionClient.update(id, request);
    }

    public void delete(Long id) {
        discussionClient.delete(id);
    }

    public List<PostResponseTo> findByNewsId(Long newsId) {
        return discussionClient.findByNewsId(newsId);
    }

    public void deleteByNewsId(Long newsId) {
        discussionClient.deleteByNewsId(newsId);
    }

    private void ensureNewsExists(Long newsId) {
        if (!newsRepository.existsById(newsId)) {
            throw new ReferenceNotFoundException(NewsService.ENTITY_NAME, newsId);
        }
    }
}
