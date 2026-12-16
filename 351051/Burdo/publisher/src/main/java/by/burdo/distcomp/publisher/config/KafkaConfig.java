package by.burdo.distcomp.publisher.config;

import by.burdo.distcomp.publisher.client.DiscussionClient;
import by.burdo.distcomp.publisher.client.kafka.KafkaDiscussionClient;
import by.burdo.distcomp.publisher.client.kafka.PostCommand;
import by.burdo.distcomp.publisher.client.kafka.PostReply;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.ConcurrentMessageListenerContainer;
import org.springframework.kafka.requestreply.ReplyingKafkaTemplate;

import java.util.UUID;

@Configuration
public class KafkaConfig {

    @Bean
    public NewTopic inTopic(PostKafkaProperties properties) {
        return TopicBuilder.name(properties.inTopic())
                .partitions(properties.partitions())
                .replicas(properties.replicas())
                .build();
    }

    @Bean
    public NewTopic outTopic(PostKafkaProperties properties) {
        return TopicBuilder.name(properties.outTopic())
                .partitions(properties.partitions())
                .replicas(properties.replicas())
                .build();
    }

    /**
     * Every publisher instance reads all replies with its own consumer group and keeps only those it waits for.
     */
    @Bean
    public ConcurrentMessageListenerContainer<String, PostReply> postRepliesContainer(
            ConcurrentKafkaListenerContainerFactory<String, PostReply> factory, PostKafkaProperties properties) {
        ConcurrentMessageListenerContainer<String, PostReply> container = factory.createContainer(properties.outTopic());
        container.getContainerProperties().setGroupId("publisher-replies-" + UUID.randomUUID());
        return container;
    }

    @Bean
    public ReplyingKafkaTemplate<String, PostCommand, PostReply> postReplyingTemplate(
            ProducerFactory<String, PostCommand> producerFactory,
            ConcurrentMessageListenerContainer<String, PostReply> postRepliesContainer,
            PostKafkaProperties properties) {
        ReplyingKafkaTemplate<String, PostCommand, PostReply> template =
                new ReplyingKafkaTemplate<>(producerFactory, postRepliesContainer);
        template.setDefaultReplyTimeout(properties.replyTimeout());
        template.setSharedReplyTopic(true);
        return template;
    }

    @Bean
    public DiscussionClient discussionClient(ReplyingKafkaTemplate<String, PostCommand, PostReply> template,
                                             PostKafkaProperties properties) {
        return new KafkaDiscussionClient(template, properties.inTopic());
    }

    /**
     * Replies are only received once OutTopic partitions are assigned, so the application waits for that before
     * it starts serving requests.
     */
    @Bean
    public ApplicationRunner awaitReplyTopicAssignment(ReplyingKafkaTemplate<String, PostCommand, PostReply> template,
                                                       PostKafkaProperties properties) {
        return args -> {
            if (!template.waitForAssignment(properties.startupTimeout())) {
                throw new IllegalStateException("Reply topic " + properties.outTopic() + " was not assigned within "
                        + properties.startupTimeout());
            }
        };
    }
}
