package by.burdo.distcomp.publisher.service;

import by.burdo.distcomp.publisher.dto.request.EditorRequestTo;
import by.burdo.distcomp.publisher.dto.response.EditorResponseTo;
import by.burdo.distcomp.publisher.exception.DuplicateValueException;
import by.burdo.distcomp.publisher.exception.EntityNotFoundException;
import by.burdo.distcomp.publisher.mapper.EditorMapper;
import by.burdo.distcomp.publisher.model.Editor;
import by.burdo.distcomp.publisher.repository.EditorRepository;
import by.burdo.distcomp.publisher.cache.CacheNames;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Service
@Validated
@Transactional
public class EditorService {

    static final String ENTITY_NAME = "Editor";

    private final EditorRepository editorRepository;
    private final NewsService newsService;
    private final EditorMapper editorMapper;

    public EditorService(EditorRepository editorRepository, NewsService newsService, EditorMapper editorMapper) {
        this.editorRepository = editorRepository;
        this.newsService = newsService;
        this.editorMapper = editorMapper;
    }

    @Transactional(readOnly = true)
    public List<EditorResponseTo> findAll(Pageable pageable) {
        return editorMapper.toResponseList(editorRepository.findAll(pageable).getContent());
    }

    @Transactional(readOnly = true)
    @Cacheable(cacheNames = CacheNames.EDITORS, key = "#id")
    public EditorResponseTo findById(Long id) {
        return editorMapper.toResponse(getExisting(id));
    }

    @CachePut(cacheNames = CacheNames.EDITORS, key = "#result.id()")
    public EditorResponseTo create(@NotNull @Valid EditorRequestTo request) {
        ensureLoginIsUnique(request.login(), null);
        Editor editor = editorMapper.toEntity(request);
        return editorMapper.toResponse(editorRepository.save(editor));
    }

    @CachePut(cacheNames = CacheNames.EDITORS, key = "#id")
    public EditorResponseTo update(@NotNull Long id, @NotNull @Valid EditorRequestTo request) {
        Editor editor = getExisting(id);
        ensureLoginIsUnique(request.login(), id);
        editorMapper.updateEntity(editor, request);
        return editorMapper.toResponse(editorRepository.save(editor));
    }

    @CacheEvict(cacheNames = CacheNames.EDITORS, key = "#id", beforeInvocation = true)
    public void delete(Long id) {
        Editor editor = getExisting(id);
        newsService.deleteByEditorId(id);
        editorRepository.delete(editor);
    }

    private Editor getExisting(Long id) {
        return editorRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(ENTITY_NAME, id));
    }

    private void ensureLoginIsUnique(String login, Long currentId) {
        editorRepository.findByLogin(login)
                .filter(existing -> !existing.getId().equals(currentId))
                .ifPresent(existing -> {
                    throw new DuplicateValueException(ENTITY_NAME, "login", login);
                });
    }
}
