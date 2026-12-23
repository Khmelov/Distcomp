package org.example.publisher.service;

import jakarta.validation.Valid;
import org.example.publisher.dto.EditorRequestTo;
import org.example.publisher.dto.EditorResponseTo;
import org.example.publisher.exception.ApiException;
import org.example.publisher.mapper.AppMapper;
import org.example.publisher.model.Editor;
import org.example.publisher.repository.CrudRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Service
@Validated
public class EditorService {

    private final CrudRepository<Editor> editorRepository;
    private final AppMapper mapper;

    public EditorService(CrudRepository<Editor> editorRepository, AppMapper mapper) {
        this.editorRepository = editorRepository;
        this.mapper = mapper;
    }

    public List<EditorResponseTo> findAll() {
        return editorRepository.findAll().stream()
                .map(mapper::toDto)
                .toList();
    }

    public EditorResponseTo findById(Long id) {
        Editor editor = editorRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, 40401, "Editor not found"));
        return mapper.toDto(editor);
    }

    public EditorResponseTo create(@Valid EditorRequestTo dto) {
        checkLoginUnique(dto.login(), null);
        Editor saved = editorRepository.save(mapper.toEntity(dto));
        return mapper.toDto(saved);
    }

    public EditorResponseTo update(Long id, @Valid EditorRequestTo dto) {
        if (id == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, 40001, "Editor id is required");
        }
        if (!editorRepository.existsById(id)) {
            throw new ApiException(HttpStatus.NOT_FOUND, 40401, "Editor not found");
        }
        checkLoginUnique(dto.login(), id);
        Editor entity = mapper.toEntity(dto);
        entity.setId(id);
        return mapper.toDto(editorRepository.update(entity));
    }

    public void delete(Long id) {
        if (!editorRepository.deleteById(id)) {
            throw new ApiException(HttpStatus.NOT_FOUND, 40401, "Editor not found");
        }
    }

    private void checkLoginUnique(String login, Long currentId) {
        for (Editor item : editorRepository.findAll()) {
            if (item.getLogin().equals(login) && !item.getId().equals(currentId)) {
                throw new ApiException(HttpStatus.FORBIDDEN, 40301, "Editor login already exists");
            }
        }
    }
}
