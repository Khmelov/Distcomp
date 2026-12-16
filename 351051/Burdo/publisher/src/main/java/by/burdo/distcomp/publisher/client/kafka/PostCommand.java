package by.burdo.distcomp.publisher.client.kafka;

import by.burdo.distcomp.publisher.dto.response.PostState;

/**
 * Message sent to InTopic. Fields that an operation does not need stay null.
 */
public record PostCommand(PostOperation operation, Long id, Long newsId, String content, PostState state) {

    public static PostCommand of(PostOperation operation) {
        return new PostCommand(operation, null, null, null, null);
    }

    public static PostCommand forPost(PostOperation operation, Long id) {
        return new PostCommand(operation, id, null, null, null);
    }

    public static PostCommand forNews(PostOperation operation, Long newsId) {
        return new PostCommand(operation, null, newsId, null, null);
    }

    /**
     * Messages of one news share a key, so they always land in the same partition of InTopic.
     */
    public String partitionKey() {
        if (newsId != null) {
            return newsId.toString();
        }
        return id == null ? null : id.toString();
    }
}
