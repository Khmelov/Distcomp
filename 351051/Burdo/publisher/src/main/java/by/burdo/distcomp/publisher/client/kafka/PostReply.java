package by.burdo.distcomp.publisher.client.kafka;

import by.burdo.distcomp.publisher.dto.response.ErrorResponseTo;
import by.burdo.distcomp.publisher.dto.response.PostResponseTo;

import java.util.List;

/**
 * Message read from OutTopic: an HTTP-like status with the posts or the error.
 */
public record PostReply(int status, List<PostResponseTo> posts, ErrorResponseTo error) {

    public boolean failed() {
        return status >= 400;
    }

    public PostResponseTo singlePost() {
        return posts.get(0);
    }
}
