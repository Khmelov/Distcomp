package by.bsuir.distcomp.discussion.kafka;

import by.bsuir.distcomp.discussion.dto.NoticeResponseTo;
import java.util.List;

public record ModerationMessage(String correlation, String operation, Long id, Long storyId,
                                String content, String state, List<NoticeResponseTo> result) {}
