package by.burdo.distcomp.discussion.kafka;

import by.burdo.distcomp.discussion.dto.request.PostRequestTo;
import by.burdo.distcomp.discussion.model.PostState;

/**
 * Message read from InTopic. Fields that an operation does not need are null.
 */
public record PostCommand(PostOperation operation, Long id, Long newsId, String content, PostState state) {

    public PostRequestTo toRequest() {
        return new PostRequestTo(id, newsId, content);
    }
}
