package by.bsuir.task310.kafka;

import by.bsuir.task310.dto.PostRequestTo;
import by.bsuir.task310.dto.PostResponseTo;
import by.bsuir.task310.dto.PostState;
import by.bsuir.task310.exception.ApiException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.kafka.KafkaException;
import org.springframework.kafka.requestreply.KafkaReplyTimeoutException;
import org.springframework.kafka.requestreply.ReplyingKafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static by.bsuir.task310.kafka.PostCommand.Operation.*;
import static by.bsuir.task310.kafka.PublisherKafkaConfig.REPLY_TIMEOUT;
import static by.bsuir.task310.kafka.PublisherKafkaConfig.REQUEST_TOPIC;

@Component
public class DiscussionClient {
    private final ReplyingKafkaTemplate<String, String, String> kafka;
    private final ObjectMapper json;

    DiscussionClient(ReplyingKafkaTemplate<String, String, String> kafka, ObjectMapper json) {
        this.kafka = kafka;
        this.json = json;
    }

    public boolean reserveId(long id, long issueId) {
        return required(request(new PostCommand(RESERVE, id, issueId, null, null)).result());
    }

    public void create(PostResponseTo pending) {
        var command = new PostCommand(CREATE, pending.id(), pending.issueId(), pending.content(), PostState.PENDING);
        try {
            kafka.send(record(command)).get(REPLY_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw unavailable();
        } catch (ExecutionException | KafkaException | org.apache.kafka.common.KafkaException | TimeoutException exception) {
            throw unavailable();
        }
    }

    public List<PostResponseTo> findAll() {
        return required(request(new PostCommand(LIST, null, null, null, null)).posts());
    }

    public PostResponseTo findById(long id) {
        return required(request(new PostCommand(GET, id, locate(id), null, null)).post());
    }

    public PostResponseTo update(PostRequestTo request) {
        return required(request(new PostCommand(UPDATE, request.id(), request.issueId(), request.content(), null)).post());
    }

    public void delete(long id) {
        request(new PostCommand(DELETE, id, locate(id), null, null));
    }

    public boolean hasPosts(long issueId) {
        return required(request(new PostCommand(EXISTS, null, issueId, null, null)).result());
    }

    private long locate(long id) {
        return required(request(new PostCommand(LOCATE, id, null, null, null)).issueId());
    }

    private PostReply request(PostCommand command) {
        long deadline = System.nanoTime() + REPLY_TIMEOUT.toNanos();
        try {
            if (!kafka.waitForAssignment(REPLY_TIMEOUT)) {
                throw unavailable();
            }
            long remaining = deadline - System.nanoTime();
            if (remaining <= 0) {
                throw replyTimeout();
            }
            var future = kafka.sendAndReceive(record(command));
            String body = future.get(Math.max(0, deadline - System.nanoTime()), TimeUnit.NANOSECONDS).value();
            PostReply reply = required(json.readValue(required(body), PostReply.class));
            if (reply.errorCode() != null) {
                int status = reply.errorCode() / 100;
                if (status < 400 || status > 599 || reply.errorMessage() == null) {
                    throw invalidReply();
                }
                throw new ApiException(reply.errorCode(), reply.errorMessage());
            }
            return reply;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw unavailable();
        } catch (TimeoutException exception) {
            throw replyTimeout();
        } catch (ExecutionException exception) {
            if (exception.getCause() instanceof KafkaReplyTimeoutException) {
                throw replyTimeout();
            }
            throw unavailable();
        } catch (KafkaException | org.apache.kafka.common.KafkaException exception) {
            throw unavailable();
        } catch (JsonProcessingException exception) {
            throw invalidReply();
        }
    }

    private ProducerRecord<String, String> record(PostCommand command) {
        try {
            String key = command.issueId() == null ? null : command.issueId().toString();
            return new ProducerRecord<>(REQUEST_TOPIC, key, json.writeValueAsString(command));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Cannot serialize post command", exception);
        }
    }

    private static <T> T required(T value) {
        if (value == null) {
            throw invalidReply();
        }
        return value;
    }

    private static ApiException invalidReply() {
        return new ApiException(50201, "Invalid response from discussion");
    }

    private static ApiException unavailable() {
        return new ApiException(50301, "Kafka unavailable");
    }

    private static ApiException replyTimeout() {
        return new ApiException(50401, "Discussion did not reply within one second");
    }
}
