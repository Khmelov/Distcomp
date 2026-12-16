package by.burdo.distcomp.discussion.kafka;

import by.burdo.distcomp.discussion.dto.response.ErrorResponseTo;
import by.burdo.distcomp.discussion.dto.response.PostResponseTo;
import by.burdo.distcomp.discussion.exception.ErrorCode;
import org.springframework.http.HttpStatus;

import java.util.List;

/**
 * Message sent to OutTopic: an HTTP-like status with the posts or the error.
 */
public record PostReply(int status, List<PostResponseTo> posts, ErrorResponseTo error) {

    public static PostReply of(HttpStatus status, PostResponseTo post) {
        return new PostReply(status.value(), List.of(post), null);
    }

    public static PostReply of(HttpStatus status, List<PostResponseTo> posts) {
        return new PostReply(status.value(), posts, null);
    }

    public static PostReply noContent() {
        return new PostReply(HttpStatus.NO_CONTENT.value(), List.of(), null);
    }

    public static PostReply error(ErrorCode errorCode, String message) {
        return new PostReply(errorCode.getStatus().value(), List.of(),
                new ErrorResponseTo(message, errorCode.getCode()));
    }
}
