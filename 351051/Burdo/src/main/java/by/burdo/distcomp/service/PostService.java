package by.burdo.distcomp.service;

import by.burdo.distcomp.dto.request.PostRequestTo;
import by.burdo.distcomp.dto.response.PostResponseTo;
import by.burdo.distcomp.exception.EntityNotFoundException;
import by.burdo.distcomp.exception.ReferenceNotFoundException;
import by.burdo.distcomp.mapper.PostMapper;
import by.burdo.distcomp.model.News;
import by.burdo.distcomp.model.Post;
import by.burdo.distcomp.repository.NewsRepository;
import by.burdo.distcomp.repository.PostRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Service
@Validated
@Transactional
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

    @Transactional(readOnly = true)
    public List<PostResponseTo> findAll(Pageable pageable) {
        return postMapper.toResponseList(postRepository.findAll(pageable).getContent());
    }

    @Transactional(readOnly = true)
    public PostResponseTo findById(Long id) {
        return postMapper.toResponse(getExisting(id));
    }

    public PostResponseTo create(@NotNull @Valid PostRequestTo request) {
        News news = getReferencedNews(request.newsId());
        Post post = postMapper.toEntity(request);
        post.setNews(news);
        return postMapper.toResponse(postRepository.save(post));
    }

    public PostResponseTo update(@NotNull Long id, @NotNull @Valid PostRequestTo request) {
        Post post = getExisting(id);
        News news = getReferencedNews(request.newsId());
        postMapper.updateEntity(post, request);
        post.setNews(news);
        return postMapper.toResponse(postRepository.save(post));
    }

    public void delete(Long id) {
        postRepository.delete(getExisting(id));
    }

    @Transactional(readOnly = true)
    public List<PostResponseTo> findByNewsId(Long newsId) {
        return postMapper.toResponseList(postRepository.findByNewsId(newsId, Sort.by("id")));
    }

    private Post getExisting(Long id) {
        return postRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(ENTITY_NAME, id));
    }

    private News getReferencedNews(Long newsId) {
        return newsRepository.findById(newsId)
                .orElseThrow(() -> new ReferenceNotFoundException(NewsService.ENTITY_NAME, newsId));
    }
}
