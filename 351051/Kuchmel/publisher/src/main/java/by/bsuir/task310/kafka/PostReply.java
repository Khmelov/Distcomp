package by.bsuir.task310.kafka;

import by.bsuir.task310.dto.PostResponseTo;

import java.util.List;

public record PostReply(PostResponseTo post, List<PostResponseTo> posts, Boolean result,
                        Long issueId, Integer errorCode, String errorMessage) {
}
