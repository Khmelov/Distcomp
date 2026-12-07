package by.bsuir.discussion.dto;

public record PostResponseTo(Long id, Long issueId, String content, PostState state) {
}
