package by.bsuir.discussion.kafka;

import by.bsuir.discussion.dto.PostRequestTo;
import by.bsuir.discussion.dto.PostState;
import by.bsuir.discussion.exception.ApiException;
import by.bsuir.discussion.service.PostService;
import com.datastax.oss.driver.api.core.DriverException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.header.Header;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.stereotype.Component;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static by.bsuir.discussion.kafka.DiscussionKafkaConfig.REPLY_TOPIC;
import static by.bsuir.discussion.kafka.DiscussionKafkaConfig.REQUEST_TOPIC;

@Component
public class PostCommandListener {
    private static final Logger LOG = LoggerFactory.getLogger(PostCommandListener.class);

    private final PostService posts;
    private final KafkaTemplate<String, String> kafka;
    private final ObjectMapper json;

    PostCommandListener(PostService posts, KafkaTemplate<String, String> kafka, ObjectMapper json) {
        this.posts = posts;
        this.kafka = kafka;
        this.json = json;
    }

    @KafkaListener(id = "postCommands", topics = REQUEST_TOPIC, groupId = "${app.kafka.discussion-group}")
    public void consume(ConsumerRecord<String, String> record) {
        Header correlation = record.headers().lastHeader(KafkaHeaders.CORRELATION_ID);
        try {
            PostCommand command = record.value() == null ? null : json.readValue(record.value(), PostCommand.class);
            validate(command, record.key());
            if (command.operation() == PostCommand.Operation.CREATE) {
                posts.completeCreation(command.id(), request(command));
            } else if (correlation != null) {
                reply(record.key(), correlation, execute(command));
            }
        } catch (ApiException exception) {
            if (correlation == null) {
                LOG.warn("Rejected post command at {}:{}: {}", record.partition(), record.offset(),
                        exception.getMessage());
            } else {
                reply(record.key(), correlation, PostReply.error(exception.code(), exception.getMessage()));
            }
        } catch (DriverException exception) {
            if (correlation == null) {
                throw exception;
            }
            LOG.warn("Cassandra rejected a post operation", exception);
            reply(record.key(), correlation, PostReply.error(50303, "Cassandra unavailable"));
        } catch (JsonProcessingException exception) {
            if (correlation == null) {
                LOG.warn("Invalid post command at {}:{}", record.partition(), record.offset());
            } else {
                reply(record.key(), correlation, PostReply.error(40001, "Invalid post command"));
            }
        }
    }

    private void validate(PostCommand command, String key) {
        if (command == null || command.operation() == null) {
            throw new ApiException(40001, "Post operation is required");
        }
        switch (command.operation()) {
            case LIST -> { }
            case LOCATE -> requireId(command.id());
            case EXISTS -> requireIssueKey(command.issueId(), key);
            case RESERVE, CREATE, GET, UPDATE, DELETE -> {
                requireId(command.id());
                requireIssueKey(command.issueId(), key);
                if (command.operation() == PostCommand.Operation.CREATE && command.state() != PostState.PENDING) {
                    throw new ApiException(40001, "A new post command must be PENDING");
                }
            }
        }
    }

    private void requireId(Long id) {
        if (id == null) {
            throw new ApiException(40001, "Post id is required");
        }
    }

    private void requireIssueKey(Long issueId, String key) {
        if (issueId == null || !issueId.toString().equals(key)) {
            throw new ApiException(40001, "Kafka key must match issueId");
        }
    }

    private PostReply execute(PostCommand command) {
        return switch (command.operation()) {
            case RESERVE -> PostReply.result(posts.reserveId(command.id(), command.issueId()));
            case LOCATE -> PostReply.located(posts.locate(command.id()));
            case GET -> PostReply.post(posts.findById(command.id()));
            case LIST -> PostReply.posts(posts.findAll());
            case UPDATE -> PostReply.post(posts.updateFromKafka(request(command)));
            case DELETE -> {
                posts.delete(command.id());
                yield PostReply.result(true);
            }
            case EXISTS -> PostReply.result(posts.hasPosts(command.issueId()));
            case CREATE -> throw new IllegalStateException("CREATE uses asynchronous processing");
        };
    }

    private PostRequestTo request(PostCommand command) {
        return new PostRequestTo(command.id(), command.issueId(), command.content(), command.state());
    }

    private void reply(String key, Header correlation, PostReply result) {
        try {
            var record = new ProducerRecord<>(REPLY_TOPIC, key, json.writeValueAsString(result));
            record.headers().add(KafkaHeaders.CORRELATION_ID, correlation.value());
            kafka.send(record).get(1, TimeUnit.SECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Sending the Kafka reply was interrupted", exception);
        } catch (JsonProcessingException | ExecutionException | TimeoutException exception) {
            throw new IllegalStateException("Cannot send the Kafka reply", exception);
        }
    }
}
