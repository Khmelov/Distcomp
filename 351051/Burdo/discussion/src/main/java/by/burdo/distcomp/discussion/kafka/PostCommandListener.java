package by.burdo.distcomp.discussion.kafka;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.stereotype.Component;

/**
 * Reads commands from InTopic and answers to the reply topic named in the request (OutTopic).
 */
@Component
public class PostCommandListener {

    private final PostCommandHandler handler;

    public PostCommandListener(PostCommandHandler handler) {
        this.handler = handler;
    }

    @KafkaListener(topics = "${app.kafka.in-topic}")
    @SendTo
    public PostReply onCommand(PostCommand command) {
        return handler.handle(command);
    }
}
