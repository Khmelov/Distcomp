package com.example.tweetapp.web;

import com.example.tweetapp.dto.ReactionMessage;
import com.example.tweetapp.dto.ReactionRequestTo;
import com.example.tweetapp.dto.ReactionResponseTo;
import com.example.tweetapp.service.ReactionKafkaService;
import com.example.tweetapp.service.ReactionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1.0/reactions")
public class ReactionController {

    private final ReactionService reactionService;
    private final ReactionKafkaService kafkaService;

    public ReactionController(ReactionService reactionService, ReactionKafkaService kafkaService) {
        this.reactionService = reactionService;
        this.kafkaService = kafkaService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReactionResponseTo create(@Valid @RequestBody ReactionRequestTo req) {
        ReactionResponseTo response = reactionService.create(req);

        ReactionMessage msg = new ReactionMessage();
        msg.setId(response.getId());
        msg.setTweetId(response.getTweetId());
        msg.setContent(response.getContent());
        msg.setState("PENDING");
        kafkaService.sendToInTopic(msg);

        return response;
    }

    @GetMapping
    public List<ReactionResponseTo> getAll() {
        return reactionService.getAll();
    }

    @GetMapping("/{id}")
    public ReactionResponseTo getById(@PathVariable Long id) {
        return reactionService.getById(id);
    }

    @PutMapping("/{id}")
    public ReactionResponseTo update(@PathVariable Long id, @Valid @RequestBody ReactionRequestTo req) {
        ReactionResponseTo response = reactionService.update(id, req);

        ReactionMessage msg = new ReactionMessage();
        msg.setId(response.getId());
        msg.setTweetId(response.getTweetId());
        msg.setContent(response.getContent());
        msg.setState("PENDING");
        kafkaService.sendToInTopic(msg);

        return response;
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        ReactionResponseTo response = reactionService.getById(id);
        reactionService.delete(id);

        ReactionMessage msg = new ReactionMessage();
        msg.setId(id);
        msg.setTweetId(response.getTweetId());
        msg.setContent(response.getContent());
        msg.setState("DELETED"); // Отправляем статус удаления
        kafkaService.sendToInTopic(msg);
    }
}