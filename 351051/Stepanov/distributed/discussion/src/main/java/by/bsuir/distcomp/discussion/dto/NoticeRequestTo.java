package by.bsuir.distcomp.discussion.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;


public record NoticeRequestTo(
        Long id,
        @NotNull Long storyId,
        @NotNull @Size(min = 2, max = 2048) String content,
        String state) {
}
