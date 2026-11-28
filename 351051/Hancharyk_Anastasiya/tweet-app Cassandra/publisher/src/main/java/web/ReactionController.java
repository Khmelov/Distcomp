package com.example.tweetapp.web;

import com.example.tweetapp.dto.ReactionRequestTo;
import com.example.tweetapp.dto.ReactionResponseTo;
import com.example.tweetapp.service.ReactionProxyService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1.0/reactions")
public class ReactionController {

    private final ReactionProxyService service;

    public ReactionController(ReactionProxyService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReactionResponseTo create(@RequestBody ReactionRequestTo req) {
        return service.create(req);
    }

    @GetMapping
    public List<ReactionResponseTo> getAll() {
        return service.getAll();
    }

    @GetMapping("/{id}")
    public ReactionResponseTo getById(@PathVariable Long id) {
        return service.getById(id);
    }

    @GetMapping("/by-tweet/{tweetId}")
    public List<ReactionResponseTo> getByTweetId(@PathVariable Long tweetId) {
        return service.getByTweetId(tweetId);
    }

    @PutMapping("/{id}")
    public ReactionResponseTo update(@PathVariable Long id, @RequestBody ReactionRequestTo req) {
        return service.update(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @DeleteMapping("/by-tweet/{tweetId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteByTweetId(@PathVariable Long tweetId) {
        service.deleteByTweetId(tweetId);
    }
}