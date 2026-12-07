package by.bsuir.task310.service;

import by.bsuir.task310.dto.PostRequestTo;
import by.bsuir.task310.dto.PostResponseTo;
import by.bsuir.task310.entity.Issue;
import by.bsuir.task310.entity.Post;
import by.bsuir.task310.exception.ApiException;
import by.bsuir.task310.mapper.PostMapper;
import by.bsuir.task310.repository.IssueRepository;
import by.bsuir.task310.repository.PostRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class PostService {
    private final PostRepository posts;
    private final IssueRepository issues;
    private final PostMapper mapper;
    private final RequestValidation validation;

    public PostService(PostRepository posts, IssueRepository issues,
                       PostMapper mapper, RequestValidation validation) {
        this.posts = posts;
        this.issues = issues;
        this.mapper = mapper;
        this.validation = validation;
    }

    @Transactional
    public PostResponseTo create(PostRequestTo request) {
        validation.validate(request);
        Issue issue = issues.findById(request.issueId())
                .orElseThrow(() -> new ApiException(40402, "Issue not found"));
        Post entity = new Post();
        mapper.update(request, entity);
        entity.setIssue(issue);
        return mapper.toResponse(posts.saveAndFlush(entity));
    }

    public List<PostResponseTo> findAll() {
        return posts.findAll(Sort.by("id")).stream().map(mapper::toResponse).toList();
    }

    public PostResponseTo findById(long id) {
        return mapper.toResponse(requireEntity(id));
    }

    @Transactional
    public PostResponseTo update(PostRequestTo request) {
        validation.validate(request);
        validation.requireId(request.id());
        long id = request.id();
        Post entity = requireEntity(id);
        Issue issue = issues.findById(request.issueId())
                .orElseThrow(() -> new ApiException(40402, "Issue not found"));
        mapper.update(request, entity);
        entity.setIssue(issue);
        posts.flush();
        return mapper.toResponse(entity);
    }

    @Transactional
    public void delete(long id) {
        Post entity = requireEntity(id);
        posts.delete(entity);
        posts.flush();
    }

    private Post requireEntity(long id) {
        return posts.findById(id).orElseThrow(() -> new ApiException(40404, "Post not found"));
    }
}
