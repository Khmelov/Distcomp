package org.example.discussion.dto;

import org.example.discussion.model.MessageState;

public record MessageResponseTo(
        Long id,
        Long issueId,
        String content,
        MessageState state
) {
}
