package by.burdo.distcomp.discussion.kafka;

import by.burdo.distcomp.discussion.DiscussionTestBase;
import by.burdo.distcomp.discussion.dto.response.PostResponseTo;
import by.burdo.distcomp.discussion.model.PostState;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.kafka.KafkaConnectionDetails;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.listener.ConcurrentMessageListenerContainer;
import org.springframework.kafka.listener.ContainerProperties;
import org.springframework.kafka.requestreply.ReplyingKafkaTemplate;
import org.springframework.kafka.support.serializer.JsonDeserializer;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Talks to the discussion module the way the publisher does: commands to InTopic, replies from OutTopic.
 */
class PostCommandListenerTest extends DiscussionTestBase {

    private static final Duration REPLY_TIMEOUT = Duration.ofSeconds(10);

    @Autowired
    private KafkaProperties kafkaProperties;

    @Autowired
    private KafkaConnectionDetails connectionDetails;

    private ReplyingKafkaTemplate<String, PostCommand, PostReply> template;

    @BeforeEach
    void startReplyingTemplate() throws InterruptedException {
        Map<String, Object> consumerProperties = kafkaProperties.buildConsumerProperties(null);
        consumerProperties.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, connectionDetails.getConsumerBootstrapServers());
        consumerProperties.put(ConsumerConfig.GROUP_ID_CONFIG, "test-publisher-" + UUID.randomUUID());
        consumerProperties.put(JsonDeserializer.VALUE_DEFAULT_TYPE, PostReply.class.getName());
        ContainerProperties containerProperties = new ContainerProperties("OutTopic");
        ConcurrentMessageListenerContainer<String, PostReply> replies = new ConcurrentMessageListenerContainer<>(
                new DefaultKafkaConsumerFactory<>(consumerProperties), containerProperties);
        Map<String, Object> producerProperties = kafkaProperties.buildProducerProperties(null);
        producerProperties.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, connectionDetails.getProducerBootstrapServers());
        template = new ReplyingKafkaTemplate<>(new DefaultKafkaProducerFactory<>(producerProperties), replies);
        template.setDefaultReplyTimeout(REPLY_TIMEOUT);
        template.setSharedReplyTopic(true);
        template.start();
        assertThat(template.waitForAssignment(REPLY_TIMEOUT)).isTrue();
    }

    @AfterEach
    void stopReplyingTemplate() {
        template.stop();
    }

    private PostReply send(PostCommand command) throws Exception {
        String key = command.newsId() != null ? command.newsId().toString() : null;
        ConsumerRecord<String, PostReply> reply =
                template.sendAndReceive(new ProducerRecord<>("InTopic", key, command)).get();
        return reply.value();
    }

    @Test
    void createModeratesAndStoresPost() throws Exception {
        long id = randomId();
        long newsId = randomId();

        PostReply created = send(new PostCommand(PostOperation.CREATE, id, newsId, "Fresh news", PostState.PENDING));
        PostReply declined = send(new PostCommand(PostOperation.CREATE, randomId(), newsId, "spam spam",
                PostState.PENDING));

        assertThat(created.status()).isEqualTo(201);
        assertThat(created.posts()).containsExactly(new PostResponseTo(id, newsId, "Fresh news", PostState.APPROVE));
        assertThat(declined.posts().get(0).state()).isEqualTo(PostState.DECLINE);
        assertThat(send(new PostCommand(PostOperation.FIND_BY_ID, id, null, null, null)).posts())
                .extracting(PostResponseTo::content).containsExactly("Fresh news");
        assertThat(send(new PostCommand(PostOperation.FIND_BY_NEWS, null, newsId, null, null)).posts()).hasSize(2);
        assertThat(send(new PostCommand(PostOperation.FIND_ALL, null, null, null, null)).posts())
                .extracting(PostResponseTo::id).contains(id);
    }

    @Test
    void updateAndDeleteChangeStoredPost() throws Exception {
        long id = randomId();
        long newsId = randomId();
        send(new PostCommand(PostOperation.CREATE, id, newsId, "First version", PostState.PENDING));

        PostReply updated = send(new PostCommand(PostOperation.UPDATE, id, newsId, "Second version",
                PostState.PENDING));
        PostReply deleted = send(new PostCommand(PostOperation.DELETE, id, newsId, null, null));
        PostReply missing = send(new PostCommand(PostOperation.FIND_BY_ID, id, null, null, null));

        assertThat(updated.posts().get(0).content()).isEqualTo("Second version");
        assertThat(deleted.status()).isEqualTo(204);
        assertThat(missing.status()).isEqualTo(404);
        assertThat(missing.error().errorCode()).isEqualTo(40401);
    }

    @Test
    void deleteByNewsRemovesAllPostsOfNews() throws Exception {
        long newsId = randomId();
        send(new PostCommand(PostOperation.CREATE, randomId(), newsId, "First post", PostState.PENDING));
        send(new PostCommand(PostOperation.CREATE, randomId(), newsId, "Second post", PostState.PENDING));

        assertThat(send(new PostCommand(PostOperation.DELETE_BY_NEWS, null, newsId, null, null)).status())
                .isEqualTo(204);
        assertThat(send(new PostCommand(PostOperation.FIND_BY_NEWS, null, newsId, null, null)).posts()).isEmpty();
    }

    @Test
    void invalidCommandIsAnsweredWithValidationError() throws Exception {
        PostReply reply = send(new PostCommand(PostOperation.CREATE, randomId(), randomId(), "x", PostState.PENDING));

        assertThat(reply.status()).isEqualTo(400);
        assertThat(reply.error().errorCode()).isEqualTo(40001);
        assertThat(reply.error().errorMessage()).contains("content");
    }
}
