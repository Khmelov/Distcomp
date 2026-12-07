package by.bsuir.task310.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record IssueRequestTo(
        Long id,
        @NotNull Long userId,
        @NotNull @Size(min = 2, max = 64) String title,
        @NotNull @Size(min = 4, max = 2048) String content,
        List<@NotNull @Size(min = 2, max = 32) String> tags) {
}
