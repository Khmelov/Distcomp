package by.bsuir.discussion.kafka;

import by.bsuir.discussion.dto.PostState;

public record PostCommand(Operation operation, Long id, Long issueId, String content, PostState state) {
    public enum Operation {
        RESERVE, CREATE, LOCATE, GET, LIST, UPDATE, DELETE, EXISTS
    }
}
