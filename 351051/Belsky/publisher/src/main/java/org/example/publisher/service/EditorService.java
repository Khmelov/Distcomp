package org.example.publisher.service;

import jakarta.validation.Valid;
import org.example.publisher.dto.EditorRequestTo;
import org.example.publisher.dto.EditorResponseTo;
import org.example.publisher.exception.ApiException;
import org.example.publisher.mapper.AppMapper;
import org.example.publisher.model.Editor;
import org.example.publisher.model.Issue;
import org.example.publisher.repository.EditorRepository;
import org.example.publisher.repository.IssueRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Service
@Validated
public class EditorService {

    private final EditorRepository editorRepository;
    private final IssueRepository issueRepository;
    private final AppMapper mapper;
    private final CacheService cache;

    public EditorService(
            EditorRepository editorRepository,
            IssueRepository issueRepository,
            AppMapper mapper,
            CacheService cache
    ) {
        this.editorRepository = editorRepository;
        this.issueRepository = issueRepository;
        this.mapper = mapper;
        this.cache = cache;
    }

    @Transactional(readOnly = true)
    public List<EditorResponseTo> findAll(Pageable pageable) {
        return editorRepository.findAll(pageable).stream()
                .map(mapper::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public EditorResponseTo findById(Long id) {
        EditorResponseTo cached = cache.get(key(id), EditorResponseTo.class);
        if (cached != null) {
            return cached;
        }
        Editor editor = editorRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, 40401, "Editor not found"));
        EditorResponseTo dto = mapper.toDto(editor);
        cache.put(key(id), dto);
        return dto;
    }

    @Transactional
    public EditorResponseTo create(@Valid EditorRequestTo dto) {
        if (editorRepository.existsByLogin(dto.login())) {
            throw new ApiException(HttpStatus.FORBIDDEN, 40301, "Editor login already exists");
        }
        Editor entity = mapper.toEntity(dto);
        entity.setId(null);
        EditorResponseTo saved = mapper.toDto(editorRepository.save(entity));
        cache.put(key(saved.id()), saved);
        return saved;
    }

    @Transactional
    public EditorResponseTo update(Long id, @Valid EditorRequestTo dto) {
        if (id == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, 40001, "Editor id is required");
        }
        if (!editorRepository.existsById(id)) {
            throw new ApiException(HttpStatus.NOT_FOUND, 40401, "Editor not found");
        }
        if (editorRepository.existsByLoginAndIdNot(dto.login(), id)) {
            throw new ApiException(HttpStatus.FORBIDDEN, 40301, "Editor login already exists");
        }
        Editor entity = mapper.toEntity(dto);
        entity.setId(id);
        EditorResponseTo saved = mapper.toDto(editorRepository.save(entity));
        cache.put(key(id), saved);
        return saved;
    }

    @Transactional
    public void delete(Long id) {
        if (!editorRepository.existsById(id)) {
            throw new ApiException(HttpStatus.NOT_FOUND, 40401, "Editor not found");
        }
        List<Long> issueIds = issueRepository.findByEditorId(id).stream()
                .map(Issue::getId)
                .toList();
        editorRepository.deleteById(id);
        cache.evict(key(id));
        for (Long issueId : issueIds) {
            cache.evict("issue:" + issueId);
        }
    }

    private String key(Long id) {
        return "editor:" + id;
    }
}
