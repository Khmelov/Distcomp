package com.example.tweetapp.service;

import com.example.tweetapp.dto.ReactionMessage;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class ReactionKafkaService {

    private final KafkaTemplate<String, ReactionMessage> kafkaTemplate;

    public ReactionKafkaService(KafkaTemplate<String, ReactionMessage> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void sendToInTopic(ReactionMessage msg) {
        // Ключ = tweetId, чтобы сообщения одного твита шли в одну партицию
        kafkaTemplate.send("InTopic", String.valueOf(msg.getTweetId()), msg);
    }

    @KafkaListener(topics = "OutTopic", groupId = "publisher-group")
    public void consumeFromOutTopic(ReactionMessage msg) {
        System.out.println("Получен ответ из Kafka: id=" + msg.getId() + ", state=" + msg.getState());
    }
}
