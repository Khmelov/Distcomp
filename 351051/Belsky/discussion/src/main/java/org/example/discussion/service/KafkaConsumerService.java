package org.example.discussion.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.ConstraintViolationException;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.example.discussion.dto.KafkaMessage;
import org.example.discussion.dto.MessageResponseTo;
import org.example.discussion.exception.ApiException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class KafkaConsumerService {

    private final MessageService messageService;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public KafkaConsumerService(
            MessageService messageService,
            KafkaTemplate<String, String> kafkaTemplate,
            ObjectMapper objectMapper
    ) {
        this.messageService = messageService;
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "InTopic", groupId = "${spring.kafka.consumer.group-id}")
    public void listen(ConsumerRecord<String, String> record) {
        KafkaMessage req;
        try {
            req = objectMapper.readValue(record.value(), KafkaMessage.class);
        } catch (Exception ex) {
            return;
        }

        if ("POST".equals(req.operation())) {
            try {
                messageService.create(req.request());
            } catch (Exception ignored) {
            }
            return;
        }

        KafkaMessage reply = handle(req);
        try {
            String payload = objectMapper.writeValueAsString(reply);
            kafkaTemplate.send("OutTopic", record.key(), payload);
        } catch (Exception ignored) {
        }
    }

    private KafkaMessage handle(KafkaMessage req) {
        try {
            return switch (req.operation()) {
                case "GET_ALL" -> {
                    List<MessageResponseTo> all = messageService.findAll();
                    yield new KafkaMessage(req.requestId(), req.operation(), null, null, null, all, null, null);
                }
                case "GET" -> {
                    MessageResponseTo one = messageService.findById(req.id());
                    yield new KafkaMessage(req.requestId(), req.operation(), req.id(), null, one, null, null, null);
                }
                case "PUT" -> {
                    MessageResponseTo updated = messageService.update(req.id(), req.request());
                    yield new KafkaMessage(req.requestId(), req.operation(), req.id(), null, updated, null, null, null);
                }
                case "DELETE" -> {
                    messageService.delete(req.id());
                    yield new KafkaMessage(req.requestId(), req.operation(), req.id(), null, null, null, null, null);
                }
                default -> error(req, 40002, "Unknown operation");
            };
        } catch (ApiException ex) {
            return error(req, ex.getErrorCode(), ex.getMessage());
        } catch (ConstraintViolationException ex) {
            return error(req, 40001, ex.getMessage());
        } catch (Exception ex) {
            return error(req, 50001, ex.getMessage());
        }
    }

    private KafkaMessage error(KafkaMessage req, int code, String message) {
        return new KafkaMessage(req.requestId(), req.operation(), req.id(), null, null, null, code, message);
    }
}
