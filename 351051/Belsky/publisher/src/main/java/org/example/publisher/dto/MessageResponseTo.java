package org.example.publisher.dto;

import org.example.publisher.model.MessageState;

public record MessageResponseTo(
        Long id,
        Long issueId,
        String content,
        MessageState state
) {
}
