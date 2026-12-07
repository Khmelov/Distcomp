package by.bsuir.task310.service;

import by.bsuir.task310.kafka.DiscussionClient;
import by.bsuir.task310.dto.PostRequestTo;
import by.bsuir.task310.dto.PostResponseTo;
import by.bsuir.task310.dto.PostState;
import by.bsuir.task310.exception.ApiException;
import by.bsuir.task310.repository.IssueRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class PostService {
    private static final long ID_EPOCH = Instant.parse("2025-01-01T00:00:00Z").toEpochMilli();
    private static final int RANDOM_BITS = 12;

    private final DiscussionClient discussion;
    private final IssueRepository issues;
    private final RequestValidation validation;

    public PostService(DiscussionClient discussion, IssueRepository issues, RequestValidation validation) {
        this.discussion = discussion;
        this.issues = issues;
        this.validation = validation;
    }

    @Transactional
    public PostResponseTo create(PostRequestTo request) {
        validation.validate(request);
        lockIssue(request.issueId());
        for (int attempt = 0; attempt < 20; attempt++) {
            long timestamp = Math.max(1, System.currentTimeMillis() - ID_EPOCH);
            long id = (timestamp << RANDOM_BITS) | ThreadLocalRandom.current().nextInt(1 << RANDOM_BITS);
            if (discussion.reserveId(id, request.issueId())) {
                PostResponseTo pending = new PostResponseTo(id, request.issueId(), request.content(), PostState.PENDING);
                discussion.create(pending);
                return pending;
            }
        }
        throw new ApiException(50302, "Could not reserve a post identifier");
    }

    public List<PostResponseTo> findAll() {
        return discussion.findAll();
    }

    public PostResponseTo findById(long id) {
        return discussion.findById(id);
    }

    @Transactional
    public PostResponseTo update(PostRequestTo request) {
        validation.validate(request);
        validation.requireId(request.id());
        discussion.findById(request.id());
        lockIssue(request.issueId());
        return discussion.update(request);
    }

    public void delete(long id) {
        discussion.delete(id);
    }

    private void lockIssue(long id) {
        issues.findForUpdate(id).orElseThrow(() -> new ApiException(40402, "Issue not found"));
    }
}
