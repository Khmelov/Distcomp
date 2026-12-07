package by.bsuir.discussion.kafka;

import by.bsuir.discussion.dto.PostResponseTo;

import java.util.List;

public record PostReply(PostResponseTo post, List<PostResponseTo> posts, Boolean result,
                        Long issueId, Integer errorCode, String errorMessage) {
    static PostReply post(PostResponseTo post) {
        return new PostReply(post, null, null, null, null, null);
    }

    static PostReply posts(List<PostResponseTo> posts) {
        return new PostReply(null, posts, null, null, null, null);
    }

    static PostReply result(boolean result) {
        return new PostReply(null, null, result, null, null, null);
    }

    static PostReply located(long issueId) {
        return new PostReply(null, null, null, issueId, null, null);
    }

    static PostReply error(int code, String message) {
        return new PostReply(null, null, null, null, code, message);
    }
}
