package by.bsuir.task310.service;

import by.bsuir.task310.cache.CacheAside;
import by.bsuir.task310.cache.CacheRegion;
import by.bsuir.task310.kafka.DiscussionClient;
import by.bsuir.task310.dto.IssueRequestTo;
import by.bsuir.task310.dto.IssueResponseTo;
import by.bsuir.task310.entity.Issue;
import by.bsuir.task310.entity.IssueTag;
import by.bsuir.task310.entity.Tag;
import by.bsuir.task310.entity.User;
import by.bsuir.task310.exception.ApiException;
import by.bsuir.task310.mapper.IssueMapper;
import by.bsuir.task310.repository.IssueRepository;
import by.bsuir.task310.repository.IssueTagRepository;

import by.bsuir.task310.repository.TagRepository;
import by.bsuir.task310.repository.UserRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class IssueService {
    private final IssueRepository issues;
    private final UserRepository users;
    private final DiscussionClient posts;
    private final TagRepository tags;
    private final IssueTagRepository issueTags;
    private final IssueMapper mapper;
    private final RequestValidation validation;
    private final CacheAside cache;

    public IssueService(IssueRepository issues, UserRepository users, DiscussionClient posts,
                        TagRepository tags, IssueTagRepository issueTags,
                        IssueMapper mapper, RequestValidation validation, CacheAside cache) {
        this.issues = issues;
        this.users = users;
        this.posts = posts;
        this.tags = tags;
        this.issueTags = issueTags;
        this.mapper = mapper;
        this.validation = validation;
        this.cache = cache;
    }

    @Transactional
    public IssueResponseTo create(IssueRequestTo request) {
        validation.validate(request);
        User user = users.findById(request.userId())
                .orElseThrow(() -> new ApiException(40401, "User not found"));
        requireUnique(request.title(), null);
        Issue entity = new Issue();
        mapper.update(request, entity);
        entity.setUser(user);
        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        entity.setCreated(now);
        entity.setModified(now);
        Issue saved = issues.saveAndFlush(entity);
        if (request.tags() != null && !request.tags().isEmpty()) {
            replaceTags(saved, request.tags());
        }
        cache.invalidateAfterCommit(CacheRegion.ISSUE, saved.getId());
        return mapper.toResponse(saved);
    }

    public List<IssueResponseTo> findAll() {
        return issues.findAll(Sort.by("id")).stream().map(mapper::toResponse).toList();
    }

    public IssueResponseTo findById(long id) {
        return mapper.toResponse(requireEntity(id));
    }

    @Transactional
    public IssueResponseTo update(IssueRequestTo request) {
        validation.validate(request);
        validation.requireId(request.id());
        long id = request.id();
        Issue entity = issues.findForUpdate(id).orElseThrow(() -> new ApiException(40402, "Issue not found"));
        User user = users.findById(request.userId())
                .orElseThrow(() -> new ApiException(40401, "User not found"));
        requireUnique(request.title(), id);
        mapper.update(request, entity);
        entity.setUser(user);
        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        Instant modified = entity.getModified();
        entity.setModified(now.isAfter(modified) ? now : modified.plus(1, ChronoUnit.MICROS));
        issues.flush();
        if (request.tags() != null) {
            replaceTags(entity, request.tags());
        }
        cache.invalidateAfterCommit(CacheRegion.ISSUE, id);
        return mapper.toResponse(entity);
    }

    @Transactional
    public void delete(long id) {
        Issue entity = issues.findForUpdate(id).orElseThrow(() -> new ApiException(40402, "Issue not found"));
        if (posts.hasPosts(id)) {
            throw new ApiException(40912, "Issue has posts");
        }
        tags.lockForLinkChanges();
        List<IssueTag> links = issueTags.findAllByIssue_Id(id);
        List<Tag> linkedTags = links.stream().map(IssueTag::getTag).toList();
        issueTags.deleteAll(links);
        issueTags.flush();
        issues.delete(entity);
        issues.flush();
        cache.invalidateAfterCommit(CacheRegion.ISSUE, id);
        deleteUnusedTags(linkedTags);
    }

    private void replaceTags(Issue issue, List<String> names) {
        tags.lockForLinkChanges();
        Set<String> missing = new LinkedHashSet<>(names);
        List<IssueTag> removed = new ArrayList<>();
        for (IssueTag link : issueTags.findAllByIssue_Id(issue.getId())) {
            if (!missing.remove(link.getTag().getName())) {
                removed.add(link);
            }
        }
        List<Tag> unlinkedTags = removed.stream().map(IssueTag::getTag).toList();
        issueTags.deleteAll(removed);
        issueTags.flush();

        for (String name : missing) {
            Tag tag = tags.findByName(name).orElseGet(() -> {
                Tag newTag = new Tag();
                newTag.setName(name);
                Tag saved = tags.save(newTag);
                cache.invalidateAfterCommit(CacheRegion.TAG, saved.getId());
                return saved;
            });
            IssueTag link = new IssueTag();
            link.setIssue(issue);
            link.setTag(tag);
            issueTags.save(link);
        }
        deleteUnusedTags(unlinkedTags);
    }

    private void deleteUnusedTags(List<Tag> candidates) {
        for (Tag tag : candidates) {
            if (!issueTags.existsByTag_Id(tag.getId())) {
                tags.delete(tag);
                cache.invalidateAfterCommit(CacheRegion.TAG, tag.getId());
            }
        }
    }

    private Issue requireEntity(long id) {
        return issues.findById(id).orElseThrow(() -> new ApiException(40402, "Issue not found"));
    }

    private void requireUnique(String title, Long currentId) {
        boolean exists = currentId == null
                ? issues.existsByTitle(title)
                : issues.existsByTitleAndIdNot(title, currentId);
        if (exists) {
            throw new ApiException(currentId == null ? 40302 : 40902, "Issue title already exists");
        }
    }
}
