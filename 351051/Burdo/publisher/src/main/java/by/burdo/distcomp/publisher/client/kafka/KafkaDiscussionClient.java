package by.burdo.distcomp.publisher.client.kafka;

import by.burdo.distcomp.publisher.client.DiscussionClient;
import by.burdo.distcomp.publisher.dto.request.PostRequestTo;
import by.burdo.distcomp.publisher.dto.response.PostResponseTo;
import by.burdo.distcomp.publisher.dto.response.PostState;
import by.burdo.distcomp.publisher.exception.DiscussionTimeoutException;
import by.burdo.distcomp.publisher.exception.DiscussionUnavailableException;
import by.burdo.distcomp.publisher.exception.RemoteServiceException;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.http.HttpStatusCode;
import org.springframework.kafka.KafkaException;
import org.springframework.kafka.requestreply.KafkaReplyTimeoutException;
import org.springframework.kafka.requestreply.ReplyingKafkaTemplate;
import org.springframework.kafka.support.KafkaHeaders;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.ExecutionException;

/**
 * Talks to the discussion module through Kafka: sends a command to InTopic and waits for the reply in OutTopic.
 * The reply topic is named in every request because the reply container reads several partitions, and the
 * template names it only for a container with a single topic or partition.
 */
public class KafkaDiscussionClient implements DiscussionClient {

    private final ReplyingKafkaTemplate<String, PostCommand, PostReply> template;
    private final String inTopic;
    private final byte[] outTopic;

    public KafkaDiscussionClient(ReplyingKafkaTemplate<String, PostCommand, PostReply> template, String inTopic,
                                 String outTopic) {
        this.template = template;
        this.inTopic = inTopic;
        this.outTopic = outTopic.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public List<PostResponseTo> findAll() {
        return request(PostCommand.of(PostOperation.FIND_ALL)).posts();
    }

    @Override
    public List<PostResponseTo> findByNewsId(Long newsId) {
        return request(PostCommand.forNews(PostOperation.FIND_BY_NEWS, newsId)).posts();
    }

    @Override
    public PostResponseTo findById(Long id) {
        return request(PostCommand.forPost(PostOperation.FIND_BY_ID, id)).singlePost();
    }

    /**
     * The post leaves the publisher as PENDING. If moderation finishes within the reply timeout, the moderated
     * post is returned; otherwise the post is still accepted and is returned as PENDING.
     */
    @Override
    public PostResponseTo create(Long id, PostRequestTo request) {
        PostCommand command = new PostCommand(PostOperation.CREATE, id, request.newsId(), request.content(),
                PostState.PENDING);
        try {
            return request(command).singlePost();
        } catch (DiscussionTimeoutException exception) {
            return new PostResponseTo(id, request.newsId(), request.content(), PostState.PENDING);
        }
    }

    @Override
    public PostResponseTo update(Long id, PostRequestTo request) {
        PostCommand command = new PostCommand(PostOperation.UPDATE, id, request.newsId(), request.content(),
                PostState.PENDING);
        return request(command).singlePost();
    }

    @Override
    public void delete(Long id) {
        request(PostCommand.forPost(PostOperation.DELETE, id));
    }

    @Override
    public void deleteByNewsId(Long newsId) {
        request(PostCommand.forNews(PostOperation.DELETE_BY_NEWS, newsId));
    }

    private PostReply request(PostCommand command) {
        ProducerRecord<String, PostCommand> record = new ProducerRecord<>(inTopic, command.partitionKey(), command);
        record.headers().add(KafkaHeaders.REPLY_TOPIC, outTopic);
        PostReply reply = sendAndAwait(record);
        if (reply.failed()) {
            throw new RemoteServiceException(HttpStatusCode.valueOf(reply.status()), reply.error());
        }
        return reply;
    }

    private PostReply sendAndAwait(ProducerRecord<String, PostCommand> record) {
        try {
            return template.sendAndReceive(record).get().value();
        } catch (ExecutionException exception) {
            if (exception.getCause() instanceof KafkaReplyTimeoutException) {
                throw new DiscussionTimeoutException();
            }
            throw new DiscussionUnavailableException();
        } catch (KafkaException exception) {
            throw new DiscussionUnavailableException();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new DiscussionUnavailableException();
        }
    }
}
