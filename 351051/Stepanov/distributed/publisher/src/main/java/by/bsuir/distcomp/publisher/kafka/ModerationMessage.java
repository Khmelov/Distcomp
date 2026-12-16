package by.bsuir.distcomp.publisher.kafka;

import by.bsuir.distcomp.publisher.dto.NoticeResponseTo;
import java.util.List;

public record ModerationMessage(String correlation, String operation, Long id, Long storyId,
                                String content, String state, List<NoticeResponseTo> result) {}
