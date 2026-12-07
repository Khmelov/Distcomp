package by.bsuir.discussion.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record PostRequestTo(
        Long id,
        @NotNull Long issueId,
        @NotNull @Size(min = 2, max = 2048) String content,
        PostState state) {
}
