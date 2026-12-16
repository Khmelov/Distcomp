package by.bsuir.distcomp.discussion.kafka;

import by.bsuir.distcomp.discussion.dto.*;
import by.bsuir.distcomp.discussion.service.ModerationService;
import by.bsuir.distcomp.discussion.service.NoticeService;
import by.bsuir.distcomp.discussion.exception.NotFoundException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import java.util.List;

@Component
public class ModerationListener {
    private final NoticeService notices;
    private final ModerationService moderation;
    private final KafkaTemplate<String, ModerationMessage> kafka;

    public ModerationListener(NoticeService notices, ModerationService moderation,
                              KafkaTemplate<String, ModerationMessage> kafka) {
        this.notices = notices;
        this.moderation = moderation;
        this.kafka = kafka;
    }

    @KafkaListener(topics = "${discussion.kafka.in-topic:InTopic}")
    public void onMessage(ModerationMessage m) {
        String state = "OK";
        List<NoticeResponseTo> result = List.of();
        try {
            switch (m.operation()) {
                case "POST", "PUT" -> {
                    state = moderation.moderate(m.content()).name();
                    var request = new NoticeRequestTo(m.id(), m.storyId(), m.content(), state);
                    result = List.of(m.operation().equals("POST") ? notices.create(request) : notices.update(request));
                }
                case "GET" -> result = List.of(notices.findById(m.id()));
                case "LIST" -> result = notices.findAll();
                case "DELETE" -> notices.delete(m.id());
                default -> throw new IllegalArgumentException(m.operation());
            }
        } catch (NotFoundException ex) {
            state = "NOT_FOUND";
        }
        var response = new ModerationMessage(m.correlation(), m.operation(), m.id(), m.storyId(),
                m.content(), state, result);
        kafka.send("OutTopic", String.valueOf(m.storyId()), response);
    }
}
