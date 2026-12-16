package by.bsuir.distcomp.publisher.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Set;

public record StoryRequestTo(
        Long id,
        @NotNull Long writerId,
        @NotNull @Size(min = 2, max = 64) String title,
        @NotNull @Size(min = 4, max = 2048) String content,
        Set<@NotNull @Size(min = 2, max = 32) String> tags) {
}
