package org.example.publisher.service;

import jakarta.validation.Valid;
import org.example.publisher.dto.IssueRequestTo;
import org.example.publisher.dto.IssueResponseTo;
import org.example.publisher.exception.ApiException;
import org.example.publisher.mapper.AppMapper;
import org.example.publisher.model.Editor;
import org.example.publisher.model.Issue;
import org.example.publisher.repository.CrudRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Validated
public class IssueService {

    private final CrudRepository<Issue> issueRepository;
    private final CrudRepository<Editor> editorRepository;
    private final AppMapper mapper;

    public IssueService(CrudRepository<Issue> issueRepository, CrudRepository<Editor> editorRepository, AppMapper mapper) {
        this.issueRepository = issueRepository;
        this.editorRepository = editorRepository;
        this.mapper = mapper;
    }

    public List<IssueResponseTo> findAll() {
        return issueRepository.findAll().stream()
                .map(mapper::toDto)
                .toList();
    }

    public IssueResponseTo findById(Long id) {
        Issue issue = issueRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, 40402, "Issue not found"));
        return mapper.toDto(issue);
    }

    public IssueResponseTo create(@Valid IssueRequestTo dto) {
        if (!editorRepository.existsById(dto.editorId())) {
            throw new ApiException(HttpStatus.NOT_FOUND, 40401, "Editor not found");
        }
        checkTitleUnique(dto.title(), null);
        Issue entity = mapper.toEntity(dto);
        LocalDateTime now = LocalDateTime.now();
        entity.setCreated(now);
        entity.setModified(now);
        return mapper.toDto(issueRepository.save(entity));
    }

    public IssueResponseTo update(Long id, @Valid IssueRequestTo dto) {
        if (id == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, 40001, "Issue id is required");
        }
        Issue existing = issueRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, 40402, "Issue not found"));
        if (!editorRepository.existsById(dto.editorId())) {
            throw new ApiException(HttpStatus.NOT_FOUND, 40401, "Editor not found");
        }
        checkTitleUnique(dto.title(), id);
        Issue entity = mapper.toEntity(dto);
        entity.setId(id);
        entity.setCreated(existing.getCreated());
        entity.setModified(LocalDateTime.now());
        return mapper.toDto(issueRepository.update(entity));
    }

    public void delete(Long id) {
        if (!issueRepository.deleteById(id)) {
            throw new ApiException(HttpStatus.NOT_FOUND, 40402, "Issue not found");
        }
    }

    private void checkTitleUnique(String title, Long currentId) {
        for (Issue item : issueRepository.findAll()) {
            if (item.getTitle().equals(title) && !item.getId().equals(currentId)) {
                throw new ApiException(HttpStatus.FORBIDDEN, 40302, "Issue title already exists");
            }
        }
    }
}
