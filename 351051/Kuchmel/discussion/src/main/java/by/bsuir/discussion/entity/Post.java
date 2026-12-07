package by.bsuir.discussion.entity;

import by.bsuir.discussion.dto.PostState;

public record Post(String country, long issueId, long id, String content, PostState state) {
}
