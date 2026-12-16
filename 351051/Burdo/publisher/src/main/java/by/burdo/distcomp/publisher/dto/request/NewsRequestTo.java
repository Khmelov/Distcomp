package by.burdo.distcomp.publisher.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record NewsRequestTo(
        Long id,
        @NotNull Long editorId,
        @NotBlank @Size(min = 2, max = 64) String title,
        @NotBlank @Size(min = 4, max = 2048) String content,
        List<@NotBlank @Size(min = 2, max = 32) String> stickers) {
}
