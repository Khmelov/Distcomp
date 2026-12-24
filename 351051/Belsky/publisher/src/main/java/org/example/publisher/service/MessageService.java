package org.example.publisher.service;

import jakarta.validation.Valid;
import org.example.publisher.dto.MessageRequestTo;
import org.example.publisher.dto.MessageResponseTo;
import org.example.publisher.exception.ApiException;
import org.example.publisher.mapper.AppMapper;
import org.example.publisher.model.Message;
import org.example.publisher.repository.IssueRepository;
import org.example.publisher.repository.MessageRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Service
@Validated
public class MessageService {

    private final MessageRepository messageRepository;
    private final IssueRepository issueRepository;
    private final AppMapper mapper;

    public MessageService(MessageRepository messageRepository, IssueRepository issueRepository, AppMapper mapper) {
        this.messageRepository = messageRepository;
        this.issueRepository = issueRepository;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<MessageResponseTo> findAll(Pageable pageable) {
        return messageRepository.findAll(pageable).stream()
                .map(mapper::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public MessageResponseTo findById(Long id) {
        Message message = messageRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, 40404, "Message not found"));
        return mapper.toDto(message);
    }

    @Transactional
    public MessageResponseTo create(@Valid MessageRequestTo dto) {
        if (!issueRepository.existsById(dto.issueId())) {
            throw new ApiException(HttpStatus.NOT_FOUND, 40402, "Issue not found");
        }
        Message entity = mapper.toEntity(dto);
        entity.setId(null);
        entity.setIssue(issueRepository.getReferenceById(dto.issueId()));
        return mapper.toDto(messageRepository.save(entity));
    }

    @Transactional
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
        entity.setIssue(issueRepository.getReferenceById(dto.issueId()));
        return mapper.toDto(messageRepository.save(entity));
    }

    @Transactional
    public void delete(Long id) {
        if (!messageRepository.existsById(id)) {
            throw new ApiException(HttpStatus.NOT_FOUND, 40404, "Message not found");
        }
        messageRepository.deleteById(id);
    }
}
