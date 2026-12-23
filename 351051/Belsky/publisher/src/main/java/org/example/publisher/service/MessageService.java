package org.example.publisher.service;

import jakarta.validation.Valid;
import org.example.publisher.dto.MessageRequestTo;
import org.example.publisher.dto.MessageResponseTo;
import org.example.publisher.exception.ApiException;
import org.example.publisher.mapper.AppMapper;
import org.example.publisher.model.Issue;
import org.example.publisher.model.Message;
import org.example.publisher.repository.CrudRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Service
@Validated
public class MessageService {

    private final CrudRepository<Message> messageRepository;
    private final CrudRepository<Issue> issueRepository;
    private final AppMapper mapper;

    public MessageService(CrudRepository<Message> messageRepository, CrudRepository<Issue> issueRepository, AppMapper mapper) {
        this.messageRepository = messageRepository;
        this.issueRepository = issueRepository;
        this.mapper = mapper;
    }

    public List<MessageResponseTo> findAll() {
        return messageRepository.findAll().stream()
                .map(mapper::toDto)
                .toList();
    }

    public MessageResponseTo findById(Long id) {
        Message message = messageRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, 40404, "Message not found"));
        return mapper.toDto(message);
    }

    public MessageResponseTo create(@Valid MessageRequestTo dto) {
        if (!issueRepository.existsById(dto.issueId())) {
            throw new ApiException(HttpStatus.NOT_FOUND, 40402, "Issue not found");
        }
        Message saved = messageRepository.save(mapper.toEntity(dto));
        return mapper.toDto(saved);
    }

    public MessageResponseTo update(Long id, @Valid MessageRequestTo dto) {
        if (id == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, 40001, "Message id is required");
        }
        if (!messageRepository.existsById(id)) {
            throw new ApiException(HttpStatus.NOT_FOUND, 40404, "Message not found");
        }
        if (!issueRepository.existsById(dto.issueId())) {
            throw new ApiException(HttpStatus.NOT_FOUND, 40402, "Issue not found");
        }
        Message entity = mapper.toEntity(dto);
        entity.setId(id);
        return mapper.toDto(messageRepository.update(entity));
    }

    public void delete(Long id) {
        if (!messageRepository.deleteById(id)) {
            throw new ApiException(HttpStatus.NOT_FOUND, 40404, "Message not found");
        }
    }
}
