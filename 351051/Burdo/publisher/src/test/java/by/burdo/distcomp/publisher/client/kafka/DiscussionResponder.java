package by.burdo.distcomp.publisher.client.kafka;

import by.burdo.distcomp.publisher.dto.response.ErrorResponseTo;
import by.burdo.distcomp.publisher.dto.response.PostResponseTo;
import by.burdo.distcomp.publisher.dto.response.PostState;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.SendTo;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Plays the discussion module on InTopic: answers commands and remembers the partition of every key.
 * Commands for {@link #SILENT_ID} get no reply, as if the discussion module were too slow.
 */
public class DiscussionResponder {

    static final long MISSING_ID = 404;
    static final long SILENT_ID = 504;

    private final Map<String, Set<Integer>> partitionsByKey = new ConcurrentHashMap<>();

    static final String LISTENER_ID = "discussion-responder";

    @KafkaListener(id = LISTENER_ID, topics = "${app.kafka.in-topic}", groupId = "test-discussion",
            containerFactory = "responderContainerFactory",
            properties = "spring.json.value.default.type=by.burdo.distcomp.publisher.client.kafka.PostCommand")
    @SendTo
    public PostReply answer(ConsumerRecord<String, PostCommand> record) {
        if (record.key() != null) {
            partitionsByKey.computeIfAbsent(record.key(), key -> ConcurrentHashMap.newKeySet()).add(record.partition());
        }
        PostCommand command = record.value();
        if (Long.valueOf(SILENT_ID).equals(command.id())) {
            return null;
        }
        if (Long.valueOf(MISSING_ID).equals(command.id())) {
            return new PostReply(404, List.of(), new ErrorResponseTo("Post with id 404 not found", 40401));
        }
        return switch (command.operation()) {
            case CREATE, UPDATE -> new PostReply(200, List.of(
                    new PostResponseTo(command.id(), command.newsId(), command.content(), PostState.APPROVE)), null);
            case FIND_BY_ID -> new PostReply(200, List.of(
                    new PostResponseTo(command.id(), 1L, "Stored content", PostState.APPROVE)), null);
            case FIND_ALL, FIND_BY_NEWS -> new PostReply(200, List.of(
                    new PostResponseTo(1L, 7L, "First", PostState.APPROVE),
                    new PostResponseTo(2L, 7L, "Second", PostState.DECLINE)), null);
            case DELETE, DELETE_BY_NEWS -> new PostReply(204, List.of(), null);
        };
    }

    public Set<Integer> partitionsOf(String key) {
        return partitionsByKey.getOrDefault(key, Set.of());
    }
}
