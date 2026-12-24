package org.example.publisher.service;

import jakarta.validation.Valid;
import org.example.publisher.dto.LabelRequestTo;
import org.example.publisher.dto.LabelResponseTo;
import org.example.publisher.exception.ApiException;
import org.example.publisher.mapper.AppMapper;
import org.example.publisher.model.Label;
import org.example.publisher.repository.LabelRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Service
@Validated
public class LabelService {

    private final LabelRepository labelRepository;
    private final AppMapper mapper;

    public LabelService(LabelRepository labelRepository, AppMapper mapper) {
        this.labelRepository = labelRepository;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<LabelResponseTo> findAll(Pageable pageable) {
        return labelRepository.findAll(pageable).stream()
                .map(mapper::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public LabelResponseTo findById(Long id) {
        Label label = labelRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, 40403, "Label not found"));
        return mapper.toDto(label);
    }

    @Transactional
    public LabelResponseTo create(@Valid LabelRequestTo dto) {
        if (labelRepository.existsByName(dto.name())) {
            throw new ApiException(HttpStatus.FORBIDDEN, 40303, "Label name already exists");
        }
        Label entity = mapper.toEntity(dto);
        entity.setId(null);
        return mapper.toDto(labelRepository.save(entity));
    }

    @Transactional
    public LabelResponseTo update(Long id, @Valid LabelRequestTo dto) {
        if (id == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, 40001, "Label id is required");
        }
        if (!labelRepository.existsById(id)) {
            throw new ApiException(HttpStatus.NOT_FOUND, 40403, "Label not found");
        }
        if (labelRepository.existsByNameAndIdNot(dto.name(), id)) {
            throw new ApiException(HttpStatus.FORBIDDEN, 40303, "Label name already exists");
        }
        Label entity = mapper.toEntity(dto);
        entity.setId(id);
        return mapper.toDto(labelRepository.save(entity));
    }

    @Transactional
    public void delete(Long id) {
        if (!labelRepository.existsById(id)) {
            throw new ApiException(HttpStatus.NOT_FOUND, 40403, "Label not found");
        }
        labelRepository.deleteById(id);
    }
}
