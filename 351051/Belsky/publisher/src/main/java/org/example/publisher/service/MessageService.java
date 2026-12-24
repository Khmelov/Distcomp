package org.example.publisher.service;

import jakarta.validation.Valid;
import org.example.publisher.dto.MessageRequestTo;
import org.example.publisher.dto.MessageResponseTo;
import org.example.publisher.exception.ApiException;
import org.example.publisher.repository.IssueRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;
import java.util.function.Supplier;

@Service
@Validated
public class MessageService {

    private final RestClient restClient;
    private final IssueRepository issueRepository;

    public MessageService(
            IssueRepository issueRepository,
            @Value("${discussion.url:http://localhost:24130/api/v1.0/messages}") String url
    ) {
        this.issueRepository = issueRepository;
        this.restClient = RestClient.create(url);
    }

    public List<MessageResponseTo> findAll() {
        return call(() -> restClient.get().retrieve().body(new ParameterizedTypeReference<>() {
        }));
    }

    public MessageResponseTo findById(Long id) {
        return call(() -> restClient.get().uri("/{id}", id).retrieve().body(MessageResponseTo.class));
    }

    public MessageResponseTo create(@Valid MessageRequestTo dto) {
        if (!issueRepository.existsById(dto.issueId())) {
            throw new ApiException(HttpStatus.NOT_FOUND, 40402, "Issue not found");
        }
        return call(() -> restClient.post().body(dto).retrieve().body(MessageResponseTo.class));
    }

    public MessageResponseTo update(Long id, @Valid MessageRequestTo dto) {
        if (id == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, 40001, "Message id is required");
        }
        if (!issueRepository.existsById(dto.issueId())) {
            throw new ApiException(HttpStatus.NOT_FOUND, 40402, "Issue not found");
        }
        return call(() -> restClient.put().uri("/{id}", id).body(dto).retrieve().body(MessageResponseTo.class));
    }

    public void delete(Long id) {
        call(() -> {
            restClient.delete().uri("/{id}", id).retrieve().toBodilessEntity();
            return null;
        });
    }

    private <T> T call(Supplier<T> action) {
        try {
            return action.get();
        } catch (RestClientResponseException ex) {
            HttpStatus status = HttpStatus.resolve(ex.getStatusCode().value());
            if (status == null) {
                status = HttpStatus.INTERNAL_SERVER_ERROR;
            }
            throw new ApiException(status, status.value() * 100 + 4, ex.getResponseBodyAsString());
        }
    }
}
