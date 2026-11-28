package com.example.tweetapp.service;

import com.example.tweetapp.dto.ReactionRequestTo;
import com.example.tweetapp.dto.ReactionResponseTo;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;
import java.util.List;

@Service
public class ReactionProxyService {

    private final RestClient restClient;

    public ReactionProxyService() {
        this.restClient = RestClient.builder()
                .baseUrl("http://127.0.0.1:24130/api/v1.0/reactions")
                .build();
    }

    public ReactionResponseTo create(ReactionRequestTo req) {
        return restClient.post()
                .body(req)
                .retrieve()
                .body(ReactionResponseTo.class);
    }

    public List<ReactionResponseTo> getAll() {
        ReactionResponseTo[] array = restClient.get()
                .retrieve()
                .body(ReactionResponseTo[].class);
        return array != null ? Arrays.asList(array) : List.of();
    }

    public ReactionResponseTo getById(Long id) {
        try {
            return restClient.get()
                    .uri("/{id}", id)
                    .retrieve()
                    .body(ReactionResponseTo.class);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Reaction not found");
        }
    }

    public List<ReactionResponseTo> getByTweetId(Long tweetId) {
        ReactionResponseTo[] array = restClient.get()
                .uri("/by-tweet/{tweetId}", tweetId)
                .retrieve()
                .body(ReactionResponseTo[].class);
        return array != null ? Arrays.asList(array) : List.of();
    }

    public ReactionResponseTo update(Long id, ReactionRequestTo req) {
        try {
            // Внимание: если discussion ожидает tweetId в URL, нужно будет поправить URI
            return restClient.put()
                    .uri("/{id}", id)
                    .body(req)
                    .retrieve()
                    .body(ReactionResponseTo.class);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Reaction not found");
        }
    }

    public void delete(Long id) {
        restClient.delete()
                .uri("/{id}", id)
                .retrieve()
                .toBodilessEntity();
    }

    public void deleteByTweetId(Long tweetId) {
        restClient.delete()
                .uri("/by-tweet/{tweetId}", tweetId)
                .retrieve()
                .toBodilessEntity();
    }
}