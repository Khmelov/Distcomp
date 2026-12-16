package by.burdo.distcomp.service;

import by.burdo.distcomp.dto.request.PostRequestTo;
import by.burdo.distcomp.dto.response.PostResponseTo;
import by.burdo.distcomp.exception.EntityNotFoundException;
import by.burdo.distcomp.exception.ReferenceNotFoundException;
import by.burdo.distcomp.mapper.PostMapper;
import by.burdo.distcomp.model.Post;
import by.burdo.distcomp.repository.NewsRepository;
import by.burdo.distcomp.repository.PostRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Service
@Validated
public class PostService {

    static final String ENTITY_NAME = "Post";

    private final PostRepository postRepository;
    private final NewsRepository newsRepository;
    private final PostMapper postMapper;

    public PostService(PostRepository postRepository, NewsRepository newsRepository, PostMapper postMapper) {
        this.postRepository = postRepository;
        this.newsRepository = newsRepository;
        this.postMapper = postMapper;
    }

    public List<PostResponseTo> findAll() {
        return postMapper.toResponseList(postRepository.findAll());
    }

    public PostResponseTo findById(Long id) {
        return postMapper.toResponse(getExisting(id));
    }

    public PostResponseTo create(@NotNull @Valid PostRequestTo request) {
        ensureNewsExists(request.newsId());
        Post post = postMapper.toEntity(request);
        return postMapper.toResponse(postRepository.save(post));
    }

    public PostResponseTo update(@NotNull Long id, @NotNull @Valid PostRequestTo request) {
        Post post = getExisting(id);
        ensureNewsExists(request.newsId());
        postMapper.updateEntity(post, request);
        return postMapper.toResponse(postRepository.save(post));
    }

    public void delete(Long id) {
        getExisting(id);
        postRepository.deleteById(id);
    }

    public List<PostResponseTo> findByNewsId(Long newsId) {
        return postMapper.toResponseList(postRepository.findByNewsId(newsId));
    }

    public void deleteByNewsId(Long newsId) {
        postRepository.findByNewsId(newsId)
                .forEach(post -> postRepository.deleteById(post.getId()));
    }

    private Post getExisting(Long id) {
        return postRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(ENTITY_NAME, id));
    }

    private void ensureNewsExists(Long newsId) {
        if (!newsRepository.existsById(newsId)) {
            throw new ReferenceNotFoundException(NewsService.ENTITY_NAME, newsId);
        }
    }
}
