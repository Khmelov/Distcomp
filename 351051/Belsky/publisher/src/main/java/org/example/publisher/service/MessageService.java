package org.example.publisher.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import org.example.publisher.dto.KafkaMessage;
import org.example.publisher.dto.MessageRequestTo;
import org.example.publisher.dto.MessageResponseTo;
import org.example.publisher.exception.ApiException;
import org.example.publisher.model.MessageState;
import org.example.publisher.repository.IssueRepository;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Service
@Validated
public class MessageService {

    private final IssueRepository issueRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final CacheService cache;
    private final ConcurrentHashMap<String, CompletableFuture<KafkaMessage>> pending = new ConcurrentHashMap<>();

    public MessageService(
            IssueRepository issueRepository,
            KafkaTemplate<String, String> kafkaTemplate,
            ObjectMapper objectMapper,
            CacheService cache
    ) {
        this.issueRepository = issueRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.cache = cache;
    }

    @KafkaListener(topics = "OutTopic", groupId = "${spring.kafka.consumer.group-id}")
    public void listenOut(String payload) {
        try {
            KafkaMessage reply = objectMapper.readValue(payload, KafkaMessage.class);
            CompletableFuture<KafkaMessage> future = pending.remove(reply.requestId());
            if (future != null) {
                future.complete(reply);
            }
        } catch (Exception ignored) {
        }
    }

    public List<MessageResponseTo> findAll() {
        KafkaMessage reply = sendAndWait("all", new KafkaMessage(UUID.randomUUID().toString(), "GET_ALL", null, null, null, null, null, null));
        return reply.responses() == null ? List.of() : reply.responses();
    }

    public MessageResponseTo findById(Long id) {
        MessageResponseTo cached = cache.get(key(id), MessageResponseTo.class);
        if (cached != null) {
            return cached;
        }
        KafkaMessage reply = sendAndWait(String.valueOf(id), new KafkaMessage(UUID.randomUUID().toString(), "GET", id, null, null, null, null, null));
        MessageResponseTo dto = reply.response();
        if (dto != null) {
            cache.put(key(id), dto);
        }
        return dto;
    }

    public MessageResponseTo create(@Valid MessageRequestTo dto) {
        if (!issueRepository.existsById(dto.issueId())) {
            throw new ApiException(HttpStatus.NOT_FOUND, 40402, "Issue not found");
        }
        long id = ThreadLocalRandom.current().nextLong(1, 1_000_000_000L);
        MessageRequestTo withId = new MessageRequestTo(id, dto.issueId(), dto.content());
        KafkaMessage msg = new KafkaMessage(UUID.randomUUID().toString(), "POST", id, withId, null, null, null, null);
        send(dto.issueId().toString(), msg);
        return new MessageResponseTo(id, dto.issueId(), dto.content(), MessageState.PENDING);
    }

    public MessageResponseTo update(Long id, @Valid MessageRequestTo dto) {
        if (id == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, 40001, "Message id is required");
        }
        if (!issueRepository.existsById(dto.issueId())) {
            throw new ApiException(HttpStatus.NOT_FOUND, 40402, "Issue not found");
        }
        KafkaMessage reply = sendAndWait(dto.issueId().toString(), new KafkaMessage(UUID.randomUUID().toString(), "PUT", id, dto, null, null, null, null));
        MessageResponseTo dtoResponse = reply.response();
        if (dtoResponse != null) {
            cache.put(key(id), dtoResponse);
        }
        return dtoResponse;
    }

    public void delete(Long id) {
        sendAndWait(String.valueOf(id), new KafkaMessage(UUID.randomUUID().toString(), "DELETE", id, null, null, null, null, null));
        cache.evict(key(id));
    }

    private void send(String key, KafkaMessage msg) {
        try {
            kafkaTemplate.send("InTopic", key, objectMapper.writeValueAsString(msg));
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, 50004, ex.getMessage());
        }
    }

    private KafkaMessage sendAndWait(String key, KafkaMessage msg) {
        CompletableFuture<KafkaMessage> future = new CompletableFuture<>();
        pending.put(msg.requestId(), future);
        try {
            send(key, msg);
            KafkaMessage reply = future.get(1, TimeUnit.SECONDS);
            if (reply.errorCode() != null) {
                HttpStatus status = HttpStatus.resolve(reply.errorCode() / 100);
                if (status == null) {
                    status = HttpStatus.INTERNAL_SERVER_ERROR;
                }
                throw new ApiException(status, reply.errorCode(), reply.errorMessage());
            }
            return reply;
        } catch (TimeoutException ex) {
            throw new ApiException(HttpStatus.GATEWAY_TIMEOUT, 50404, "Discussion service timeout");
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, 50004, ex.getMessage());
        } finally {
            pending.remove(msg.requestId());
        }
    }

    private String key(Long id) {
        return "message:" + id;
    }
}
