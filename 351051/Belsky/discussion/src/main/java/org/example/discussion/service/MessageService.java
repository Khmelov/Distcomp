package org.example.discussion.service;

import jakarta.validation.Valid;
import org.example.discussion.dto.MessageRequestTo;
import org.example.discussion.dto.MessageResponseTo;
import org.example.discussion.exception.ApiException;
import org.example.discussion.mapper.MessageMapper;
import org.example.discussion.model.Message;
import org.example.discussion.model.MessageState;
import org.example.discussion.repository.MessageRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
@Validated
public class MessageService {

    private final MessageRepository messageRepository;
    private final MessageMapper mapper;

    public MessageService(MessageRepository messageRepository, MessageMapper mapper) {
        this.messageRepository = messageRepository;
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
        Message entity = mapper.toEntity(dto);
        if (entity.getId() == null) {
            entity.setId(ThreadLocalRandom.current().nextLong(1, 1_000_000_000L));
        }
        entity.setCountry("default");
        entity.setState(moderate(dto.content()));
        return mapper.toDto(messageRepository.save(entity));
    }

    public MessageResponseTo update(Long id, @Valid MessageRequestTo dto) {
        if (id == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, 40001, "Message id is required");
        }
        Message existing = messageRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, 40404, "Message not found"));
        Message entity = mapper.toEntity(dto);
        entity.setId(id);
        entity.setCountry(existing.getCountry());
        entity.setState(moderate(dto.content()));
        return mapper.toDto(messageRepository.save(entity));
    }

    public void delete(Long id) {
        if (!messageRepository.existsById(id)) {
            throw new ApiException(HttpStatus.NOT_FOUND, 40404, "Message not found");
        }
        messageRepository.deleteById(id);
    }

    private MessageState moderate(String content) {
        String lower = content.toLowerCase();
        if (lower.contains("spam") || lower.contains("bad")) {
            return MessageState.DECLINE;
        }
        return MessageState.APPROVE;
    }
}
