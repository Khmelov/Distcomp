package org.example.publisher.dto;

public record MessageResponseTo(
        Long id,
        Long issueId,
        String content
) {
}
