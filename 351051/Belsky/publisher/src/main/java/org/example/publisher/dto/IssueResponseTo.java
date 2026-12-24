package org.example.publisher.dto;

import java.time.LocalDateTime;

public record IssueResponseTo(
        Long id,
        Long editorId,
        String title,
        String content,
        LocalDateTime created,
        LocalDateTime modified
) {
}
