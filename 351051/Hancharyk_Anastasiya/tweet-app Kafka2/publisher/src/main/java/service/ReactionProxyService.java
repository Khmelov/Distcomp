package com.example.tweetapp.service;

import com.example.tweetapp.dto.ReactionRequestTo;
import com.example.tweetapp.dto.ReactionResponseTo;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;
import java.util.List;

@Service
public class ReactionProxyService {
    private final RestClient restClient = RestClient.builder().baseUrl("http://127.0.0.1:24130/api/v1.0/reactions").build();

    public ReactionResponseTo create(ReactionRequestTo req) {
        return restClient.post().body(req).retrieve().body(ReactionResponseTo.class);
    }

    public List<ReactionResponseTo> getAll() {
        ReactionResponseTo[] array = restClient.get().retrieve().body(ReactionResponseTo[].class);
        return array != null ? Arrays.asList(array) : List.of();
    }

    public ReactionResponseTo getById(Long id) {
        try {
            return restClient.get().uri("/{id}", id).retrieve().body(ReactionResponseTo.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Reaction not found");
        }
    }

    public ReactionResponseTo update(Long id, ReactionRequestTo req) {
        try {
            return restClient.put().uri("/{id}", id).body(req).retrieve().body(ReactionResponseTo.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Reaction not found");
        }
    }

    public void delete(Long id) {
        try {
            restClient.delete().uri("/{id}", id).retrieve().toBodilessEntity();
        } catch (HttpClientErrorException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Reaction not found");
        }
    }
}