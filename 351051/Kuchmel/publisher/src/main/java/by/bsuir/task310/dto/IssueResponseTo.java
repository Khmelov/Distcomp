package by.bsuir.task310.dto;

import java.time.Instant;

public record IssueResponseTo(Long id, Long userId, String title, String content, Instant created, Instant modified) {
}
