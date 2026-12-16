package by.burdo.distcomp.discussion.service;

import by.burdo.distcomp.discussion.dto.request.PostRequestTo;
import by.burdo.distcomp.discussion.dto.response.PostResponseTo;
import by.burdo.distcomp.discussion.exception.EntityNotFoundException;
import by.burdo.distcomp.discussion.mapper.PostMapper;
import by.burdo.distcomp.discussion.model.Post;
import by.burdo.distcomp.discussion.repository.IdGenerator;
import by.burdo.distcomp.discussion.repository.PostRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Service
@Validated
public class PostService {

    private static final String ENTITY_NAME = "Post";

    private final PostRepository postRepository;
    private final IdGenerator idGenerator;
    private final PostMapper postMapper;

    public PostService(PostRepository postRepository, IdGenerator idGenerator, PostMapper postMapper) {
        this.postRepository = postRepository;
        this.idGenerator = idGenerator;
        this.postMapper = postMapper;
    }

    public List<PostResponseTo> findAll() {
        return postMapper.toResponseList(postRepository.findAll());
    }

    public List<PostResponseTo> findByNewsId(Long newsId) {
        return postMapper.toResponseList(postRepository.findByNewsId(newsId));
    }

    public PostResponseTo findById(Long id) {
        return postMapper.toResponse(getExisting(id));
    }

    public PostResponseTo create(@NotNull @Valid PostRequestTo request) {
        Post post = postMapper.toEntity(idGenerator.nextId(), request);
        return postMapper.toResponse(postRepository.insert(post));
    }

    public PostResponseTo update(@NotNull Long id, @NotNull @Valid PostRequestTo request) {
        Post previous = getExisting(id);
        Post current = postMapper.toEntity(id, request);
        return postMapper.toResponse(postRepository.update(previous, current));
    }

    public void delete(Long id) {
        postRepository.delete(getExisting(id));
    }

    public void deleteByNewsId(Long newsId) {
        postRepository.deleteByNewsId(newsId);
    }

    private Post getExisting(Long id) {
        return postRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(ENTITY_NAME, id));
    }
}
