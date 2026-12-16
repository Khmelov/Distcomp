package by.burdo.distcomp.service;

import by.burdo.distcomp.dto.request.EditorRequestTo;
import by.burdo.distcomp.dto.response.EditorResponseTo;
import by.burdo.distcomp.exception.DuplicateValueException;
import by.burdo.distcomp.exception.EntityNotFoundException;
import by.burdo.distcomp.mapper.EditorMapper;
import by.burdo.distcomp.model.Editor;
import by.burdo.distcomp.repository.EditorRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Service
@Validated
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

    public List<EditorResponseTo> findAll() {
        return editorMapper.toResponseList(editorRepository.findAll());
    }

    public EditorResponseTo findById(Long id) {
        return editorMapper.toResponse(getExisting(id));
    }

    public EditorResponseTo create(@NotNull @Valid EditorRequestTo request) {
        ensureLoginIsUnique(request.login(), null);
        Editor editor = editorMapper.toEntity(request);
        return editorMapper.toResponse(editorRepository.save(editor));
    }

    public EditorResponseTo update(@NotNull Long id, @NotNull @Valid EditorRequestTo request) {
        Editor editor = getExisting(id);
        ensureLoginIsUnique(request.login(), id);
        editorMapper.updateEntity(editor, request);
        return editorMapper.toResponse(editorRepository.save(editor));
    }

    public void delete(Long id) {
        getExisting(id);
        newsService.deleteByEditorId(id);
        editorRepository.deleteById(id);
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
