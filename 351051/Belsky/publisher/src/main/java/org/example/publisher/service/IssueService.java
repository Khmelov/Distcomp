package org.example.publisher.service;

import jakarta.validation.Valid;
import org.example.publisher.dto.IssueRequestTo;
import org.example.publisher.dto.IssueResponseTo;
import org.example.publisher.exception.ApiException;
import org.example.publisher.mapper.AppMapper;
import org.example.publisher.model.Issue;
import org.example.publisher.model.Label;
import org.example.publisher.repository.EditorRepository;
import org.example.publisher.repository.IssueRepository;
import org.example.publisher.repository.LabelRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@Validated
public class IssueService {

    private final IssueRepository issueRepository;
    private final EditorRepository editorRepository;
    private final LabelRepository labelRepository;
    private final AppMapper mapper;
    private final CacheService cache;

    public IssueService(
            IssueRepository issueRepository,
            EditorRepository editorRepository,
            LabelRepository labelRepository,
            AppMapper mapper,
            CacheService cache
    ) {
        this.issueRepository = issueRepository;
        this.editorRepository = editorRepository;
        this.labelRepository = labelRepository;
        this.mapper = mapper;
        this.cache = cache;
    }

    @Transactional(readOnly = true)
    public List<IssueResponseTo> findAll(Pageable pageable) {
        return issueRepository.findAll(pageable).stream()
                .map(mapper::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public IssueResponseTo findById(Long id) {
        IssueResponseTo cached = cache.get(key(id), IssueResponseTo.class);
        if (cached != null) {
            return cached;
        }
        Issue issue = issueRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, 40402, "Issue not found"));
        IssueResponseTo dto = mapper.toDto(issue);
        cache.put(key(id), dto);
        return dto;
    }

    @Transactional
    public IssueResponseTo create(@Valid IssueRequestTo dto) {
        if (!editorRepository.existsById(dto.editorId())) {
            throw new ApiException(HttpStatus.NOT_FOUND, 40401, "Editor not found");
        }
        if (issueRepository.existsByTitle(dto.title())) {
            throw new ApiException(HttpStatus.FORBIDDEN, 40302, "Issue title already exists");
        }
        Issue entity = mapper.toEntity(dto);
        entity.setId(null);
        entity.setEditor(editorRepository.getReferenceById(dto.editorId()));
        if (dto.labels() != null && !dto.labels().isEmpty()) {
            entity.setLabels(resolveLabels(dto.labels()));
        }
        LocalDateTime now = LocalDateTime.now();
        entity.setCreated(now);
        entity.setModified(now);
        IssueResponseTo saved = mapper.toDto(issueRepository.save(entity));
        cache.put(key(saved.id()), saved);
        return saved;
    }

    @Transactional
    public IssueResponseTo update(Long id, @Valid IssueRequestTo dto) {
        if (id == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, 40001, "Issue id is required");
        }
        Issue existing = issueRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, 40402, "Issue not found"));
        if (!editorRepository.existsById(dto.editorId())) {
            throw new ApiException(HttpStatus.NOT_FOUND, 40401, "Editor not found");
        }
        if (issueRepository.existsByTitleAndIdNot(dto.title(), id)) {
            throw new ApiException(HttpStatus.FORBIDDEN, 40302, "Issue title already exists");
        }
        Issue entity = mapper.toEntity(dto);
        entity.setId(id);
        entity.setEditor(editorRepository.getReferenceById(dto.editorId()));
        entity.setCreated(existing.getCreated());
        entity.setModified(LocalDateTime.now());
        if (dto.labels() != null) {
            entity.setLabels(resolveLabels(dto.labels()));
        } else {
            entity.setLabels(existing.getLabels());
        }
        IssueResponseTo saved = mapper.toDto(issueRepository.save(entity));
        cache.put(key(id), saved);
        return saved;
    }

    @Transactional
    public void delete(Long id) {
        Issue issue = issueRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, 40402, "Issue not found"));
        List<Long> labelIds = issue.getLabels().stream()
                .map(Label::getId)
                .toList();
        issueRepository.delete(issue);
        issueRepository.flush();
        cache.evict(key(id));
        for (Long labelId : labelIds) {
            if (!issueRepository.existsByLabelsId(labelId)) {
                labelRepository.deleteById(labelId);
                cache.evict("label:" + labelId);
            }
        }
    }

    private Set<Label> resolveLabels(List<String> names) {
        Set<Label> result = new HashSet<>();
        for (String name : names) {
            Label label = labelRepository.findByName(name).orElseGet(() -> {
                Label created = new Label();
                created.setName(name);
                return labelRepository.save(created);
            });
            result.add(label);
        }
        return result;
    }

    private String key(Long id) {
        return "issue:" + id;
    }
}
