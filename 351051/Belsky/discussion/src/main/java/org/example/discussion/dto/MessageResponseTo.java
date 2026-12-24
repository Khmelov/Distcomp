package org.example.discussion.dto;

public record MessageResponseTo(
        Long id,
        Long issueId,
        String content
) {
}
