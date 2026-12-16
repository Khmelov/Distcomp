package by.burdo.distcomp.discussion.dto.response;

import by.burdo.distcomp.discussion.model.PostState;

public record PostResponseTo(Long id, Long newsId, String content, PostState state) {
}
