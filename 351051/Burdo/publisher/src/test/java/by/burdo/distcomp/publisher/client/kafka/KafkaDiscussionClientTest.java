package by.burdo.distcomp.publisher.client.kafka;

import by.burdo.distcomp.publisher.SharedContainers;
import by.burdo.distcomp.publisher.client.DiscussionClient;
import by.burdo.distcomp.publisher.dto.request.PostRequestTo;
import by.burdo.distcomp.publisher.dto.response.PostResponseTo;
import by.burdo.distcomp.publisher.dto.response.PostState;
import by.burdo.distcomp.publisher.exception.DiscussionTimeoutException;
import by.burdo.distcomp.publisher.exception.RemoteServiceException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.context.ImportTestcontainers;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.MessageListenerContainer;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ImportTestcontainers(SharedContainers.class)
@Import(KafkaDiscussionClientTest.ResponderConfig.class)
class KafkaDiscussionClientTest {

    @TestConfiguration
    static class ResponderConfig {

        @Bean
        DiscussionResponder discussionResponder() {
            return new DiscussionResponder();
        }

        @Bean
        ConcurrentKafkaListenerContainerFactory<String, PostCommand> responderContainerFactory(
                ConsumerFactory<String, PostCommand> consumerFactory, ProducerFactory<String, PostReply> producerFactory) {
            ConcurrentKafkaListenerContainerFactory<String, PostCommand> factory =
                    new ConcurrentKafkaListenerContainerFactory<>();
            factory.setConsumerFactory(consumerFactory);
            factory.setReplyTemplate(new KafkaTemplate<>(producerFactory));
            return factory;
        }
    }

    @Autowired
    private DiscussionClient client;

    @Autowired
    private DiscussionResponder responder;

    @Autowired
    private KafkaListenerEndpointRegistry listenerRegistry;

    @BeforeEach
    void waitUntilResponderListens() throws InterruptedException {
        MessageListenerContainer container = listenerRegistry.getListenerContainer(DiscussionResponder.LISTENER_ID);
        long deadline = System.nanoTime() + Duration.ofSeconds(30).toNanos();
        while (container.getAssignedPartitions() == null || container.getAssignedPartitions().isEmpty()) {
            assertThat(System.nanoTime()).as("responder partitions assigned").isLessThan(deadline);
            Thread.sleep(50);
        }
    }

    @Test
    void createSendsPostAndReturnsModeratedReply() {
        PostResponseTo post = client.create(10L, new PostRequestTo(null, 3L, "Hello world"));

        assertThat(post).isEqualTo(new PostResponseTo(10L, 3L, "Hello world", PostState.APPROVE));
    }

    @Test
    void createReturnsPendingPostWhenModerationDoesNotAnswer() {
        PostResponseTo post = client.create(DiscussionResponder.SILENT_ID, new PostRequestTo(null, 3L, "Hello world"));

        assertThat(post).isEqualTo(
                new PostResponseTo(DiscussionResponder.SILENT_ID, 3L, "Hello world", PostState.PENDING));
    }

    @Test
    void queriesReturnRepliedPosts() {
        assertThat(client.findById(11L).content()).isEqualTo("Stored content");
        assertThat(client.findAll()).extracting(PostResponseTo::id).containsExactly(1L, 2L);
        assertThat(client.findByNewsId(7L)).extracting(PostResponseTo::state)
                .containsExactly(PostState.APPROVE, PostState.DECLINE);
        assertThat(client.update(12L, new PostRequestTo(12L, 3L, "Changed")).content()).isEqualTo("Changed");
    }

    @Test
    void deletesCompleteWithoutError() {
        client.delete(13L);
        client.deleteByNewsId(7L);
        assertThat(responder.partitionsOf("13")).hasSize(1);
    }

    @Test
    void errorReplyBecomesRemoteServiceException() {
        assertThatThrownBy(() -> client.findById(DiscussionResponder.MISSING_ID))
                .isInstanceOfSatisfying(RemoteServiceException.class, exception -> {
                    assertThat(exception.getStatus().value()).isEqualTo(404);
                    assertThat(exception.getError().errorCode()).isEqualTo(40401);
                });
    }

    @Test
    void missingReplyTimesOut() {
        assertThatThrownBy(() -> client.findById(DiscussionResponder.SILENT_ID))
                .isInstanceOf(DiscussionTimeoutException.class);
    }

    @Test
    void messagesOfOneNewsGoToOnePartition() {
        long newsId = 77L;
        for (long id = 100; id < 110; id++) {
            client.create(id, new PostRequestTo(null, newsId, "Content " + id));
        }
        client.update(100L, new PostRequestTo(100L, newsId, "Changed"));
        client.findByNewsId(newsId);

        assertThat(responder.partitionsOf(String.valueOf(newsId))).hasSize(1);
    }
}
