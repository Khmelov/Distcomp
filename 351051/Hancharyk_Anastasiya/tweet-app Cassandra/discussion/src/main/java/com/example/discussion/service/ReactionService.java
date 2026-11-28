package com.example.discussion.service;

import com.example.discussion.dto.ReactionRequestTo;
import com.example.discussion.dto.ReactionResponseTo;
import com.example.discussion.model.Reaction;
import com.example.discussion.repository.ReactionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@Service
public class ReactionService {

    private final ReactionRepository repo;

    public ReactionService(ReactionRepository repo) {
        this.repo = repo;
    }

    public ReactionResponseTo create(ReactionRequestTo req) {
        // Если id передан в запросе, используем его. Иначе генерируем случайный.
        Long newId = (req.getId() != null) ? req.getId() : ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE);

        Reaction.Key key = new Reaction.Key(req.getTweetId(), newId);
        Reaction r = new Reaction(key, req.getContent());
        return toDto(repo.save(r));
    }

    public List<ReactionResponseTo> getAll() {
        return repo.findAll().stream().map(this::toDto).collect(Collectors.toList());
    }

    public ReactionResponseTo getById(Long tweetId, Long id) {
        Reaction.Key key = new Reaction.Key(tweetId, id);
        return repo.findById(key).map(this::toDto)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Reaction not found"));
    }

    public ReactionResponseTo getByIdOnly(Long id) {
        return repo.findByIdOnly(id).map(this::toDto)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Reaction not found"));
    }

    public ReactionResponseTo update(Long tweetId, Long id, ReactionRequestTo req) {
        Reaction.Key key = new Reaction.Key(tweetId, id);
        Reaction r = repo.findById(key)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Reaction not found"));
        r.setContent(req.getContent());
        return toDto(repo.save(r));
    }

    public void delete(Long tweetId, Long id) {
        Reaction.Key key = new Reaction.Key(tweetId, id);
        if (!repo.existsById(key))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Reaction not found");
        repo.deleteById(key);
    }

    public List<ReactionResponseTo> getByTweetId(Long tweetId) {
        return repo.findByTweetId(tweetId).stream().map(this::toDto).collect(Collectors.toList());
    }

    public void deleteByTweetId(Long tweetId) {
        repo.findByTweetId(tweetId).forEach(r -> repo.deleteById(r.getKey()));
    }

    private ReactionResponseTo toDto(Reaction r) {
        ReactionResponseTo dto = new ReactionResponseTo();
        dto.setId(r.getKey().getId());
        dto.setTweetId(r.getKey().getTweetId());
        dto.setContent(r.getContent());
        return dto;
    }
}