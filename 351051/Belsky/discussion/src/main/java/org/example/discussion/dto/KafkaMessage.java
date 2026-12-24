package org.example.discussion.dto;

import java.util.List;

public record KafkaMessage(
        String requestId,
        String operation,
        Long id,
        MessageRequestTo request,
        MessageResponseTo response,
        List<MessageResponseTo> responses,
        Integer errorCode,
        String errorMessage
) {
}
