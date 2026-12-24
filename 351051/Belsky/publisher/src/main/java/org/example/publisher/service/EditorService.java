package org.example.publisher.service;

import jakarta.validation.Valid;
import org.example.publisher.dto.EditorRequestTo;
import org.example.publisher.dto.EditorResponseTo;
import org.example.publisher.exception.ApiException;
import org.example.publisher.mapper.AppMapper;
import org.example.publisher.model.Editor;
import org.example.publisher.repository.EditorRepository;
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
    private final AppMapper mapper;

    public EditorService(EditorRepository editorRepository, AppMapper mapper) {
        this.editorRepository = editorRepository;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<EditorResponseTo> findAll(Pageable pageable) {
        return editorRepository.findAll(pageable).stream()
                .map(mapper::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public EditorResponseTo findById(Long id) {
        Editor editor = editorRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, 40401, "Editor not found"));
        return mapper.toDto(editor);
    }

    @Transactional
    public EditorResponseTo create(@Valid EditorRequestTo dto) {
        if (editorRepository.existsByLogin(dto.login())) {
            throw new ApiException(HttpStatus.FORBIDDEN, 40301, "Editor login already exists");
        }
        Editor entity = mapper.toEntity(dto);
        entity.setId(null);
        return mapper.toDto(editorRepository.save(entity));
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
        return mapper.toDto(editorRepository.save(entity));
    }

    @Transactional
    public void delete(Long id) {
        if (!editorRepository.existsById(id)) {
            throw new ApiException(HttpStatus.NOT_FOUND, 40401, "Editor not found");
        }
        editorRepository.deleteById(id);
    }
}
