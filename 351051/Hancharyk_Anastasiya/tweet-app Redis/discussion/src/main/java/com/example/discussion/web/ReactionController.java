package com.example.discussion.web;

import com.example.discussion.dto.ReactionRequestTo;
import com.example.discussion.dto.ReactionResponseTo;
import com.example.discussion.service.ReactionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1.0/reactions")
public class ReactionController {

    private final ReactionService service;

    public ReactionController(ReactionService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReactionResponseTo create(@Valid @RequestBody ReactionRequestTo req) {
        return service.create(req);
    }

    @GetMapping
    public List<ReactionResponseTo> getAll() {
        return service.getAll();
    }

    @GetMapping("/{id}")
    public ReactionResponseTo getByIdOnly(@PathVariable Long id) {
        return service.getByIdOnly(id);
    }

    @GetMapping("/{tweetId}/{id}")
    public ReactionResponseTo getById(@PathVariable Long tweetId, @PathVariable Long id) {
        return service.getById(tweetId, id);
    }

    @PutMapping("/{id}")
    public ReactionResponseTo updateByIdOnly(@PathVariable Long id, @Valid @RequestBody ReactionRequestTo req) {
        ReactionResponseTo existing = service.getByIdOnly(id);
        return service.update(existing.getTweetId(), id, req);
    }

    @PutMapping("/{tweetId}/{id}")
    public ReactionResponseTo update(@PathVariable Long tweetId,
                                     @PathVariable Long id,
                                     @Valid @RequestBody ReactionRequestTo req) {
        return service.update(tweetId, id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteByIdOnly(@PathVariable Long id) {
        ReactionResponseTo existing = service.getByIdOnly(id);
        service.delete(existing.getTweetId(), id);
    }

    @DeleteMapping("/{tweetId}/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long tweetId, @PathVariable Long id) {
        service.delete(tweetId, id);
    }

    @GetMapping("/by-tweet/{tweetId}")
    public List<ReactionResponseTo> getByTweetId(@PathVariable Long tweetId) {
        return service.getByTweetId(tweetId);
    }

    @DeleteMapping("/by-tweet/{tweetId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteByTweetId(@PathVariable Long tweetId) {
        service.deleteByTweetId(tweetId);
    }
}