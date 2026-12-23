package org.example.publisher.service;

import jakarta.validation.Valid;
import org.example.publisher.dto.LabelRequestTo;
import org.example.publisher.dto.LabelResponseTo;
import org.example.publisher.exception.ApiException;
import org.example.publisher.mapper.AppMapper;
import org.example.publisher.model.Label;
import org.example.publisher.repository.CrudRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Service
@Validated
public class LabelService {

    private final CrudRepository<Label> labelRepository;
    private final AppMapper mapper;

    public LabelService(CrudRepository<Label> labelRepository, AppMapper mapper) {
        this.labelRepository = labelRepository;
        this.mapper = mapper;
    }

    public List<LabelResponseTo> findAll() {
        return labelRepository.findAll().stream()
                .map(mapper::toDto)
                .toList();
    }

    public LabelResponseTo findById(Long id) {
        Label label = labelRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, 40403, "Label not found"));
        return mapper.toDto(label);
    }

    public LabelResponseTo create(@Valid LabelRequestTo dto) {
        checkNameUnique(dto.name(), null);
        Label saved = labelRepository.save(mapper.toEntity(dto));
        return mapper.toDto(saved);
    }

    public LabelResponseTo update(Long id, @Valid LabelRequestTo dto) {
        if (id == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, 40001, "Label id is required");
        }
        if (!labelRepository.existsById(id)) {
            throw new ApiException(HttpStatus.NOT_FOUND, 40403, "Label not found");
        }
        checkNameUnique(dto.name(), id);
        Label entity = mapper.toEntity(dto);
        entity.setId(id);
        return mapper.toDto(labelRepository.update(entity));
    }

    public void delete(Long id) {
        if (!labelRepository.deleteById(id)) {
            throw new ApiException(HttpStatus.NOT_FOUND, 40403, "Label not found");
        }
    }

    private void checkNameUnique(String name, Long currentId) {
        for (Label item : labelRepository.findAll()) {
            if (item.getName().equals(name) && !item.getId().equals(currentId)) {
                throw new ApiException(HttpStatus.FORBIDDEN, 40303, "Label name already exists");
            }
        }
    }
}
