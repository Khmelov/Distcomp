package com.example.discussion.service;

import com.example.discussion.dto.ReactionMessage;
import com.example.discussion.model.Reaction;
import com.example.discussion.repository.ReactionRepository;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.ThreadLocalRandom;

@Service
public class ModerationConsumer {

    private final ReactionRepository repo;
    private final KafkaTemplate<String, ReactionMessage> kafkaTemplate;

    public ModerationConsumer(ReactionRepository repo, KafkaTemplate<String, ReactionMessage> kafkaTemplate) {
        this.repo = repo;
        this.kafkaTemplate = kafkaTemplate;
    }

    @KafkaListener(topics = "InTopic", groupId = "discussion-group")
    public void moderate(ReactionMessage msg) {
        // 1. Обработка удаления
        if ("DELETED".equals(msg.getState())) {
            Reaction.Key key = new Reaction.Key(msg.getTweetId(), msg.getId());
            if (repo.existsById(key)) {
                repo.deleteById(key);
            }
            return;
        }

        // 2. Обработка создания/обновления
        String state = msg.getContent().toLowerCase().contains("bad") ? "DECLINE" : "APPROVE";
        Long id = (msg.getId() != null) ? msg.getId() : ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE);

        Reaction.Key key = new Reaction.Key(msg.getTweetId(), id);
        Reaction reaction = new Reaction(key, msg.getContent());
        reaction.setState(state);

        repo.save(reaction);

        msg.setState(state);
        msg.setId(id);
        kafkaTemplate.send("OutTopic", String.valueOf(msg.getTweetId()), msg);
    }
}