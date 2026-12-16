package by.burdo.distcomp.dto.response;

import java.time.LocalDateTime;

public record NewsResponseTo(
        Long id,
        Long editorId,
        String title,
        String content,
        LocalDateTime created,
        LocalDateTime modified) {
}
