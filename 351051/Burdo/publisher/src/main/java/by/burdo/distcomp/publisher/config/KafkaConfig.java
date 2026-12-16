package by.burdo.distcomp.publisher.config;

import by.burdo.distcomp.publisher.client.DiscussionClient;
import by.burdo.distcomp.publisher.client.kafka.KafkaDiscussionClient;
import by.burdo.distcomp.publisher.client.kafka.PostCommand;
import by.burdo.distcomp.publisher.client.kafka.PostReply;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.ConcurrentMessageListenerContainer;
import org.springframework.kafka.requestreply.ReplyingKafkaTemplate;
import org.springframework.kafka.support.TopicPartitionOffset;
import org.springframework.kafka.support.TopicPartitionOffset.SeekPosition;

import java.util.UUID;
import java.util.stream.IntStream;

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
     * Every publisher instance reads all replies and keeps only those it waits for. The partitions of OutTopic are
     * assigned directly instead of through a consumer group: a new group would wait for a rebalance (3 s by
     * default) before the first reply could arrive, and requests sent meanwhile would time out.
     */
    @Bean
    public ConcurrentMessageListenerContainer<String, PostReply> postRepliesContainer(
            ConcurrentKafkaListenerContainerFactory<String, PostReply> factory, KafkaAdmin kafkaAdmin,
            NewTopic outTopic) {
        kafkaAdmin.createOrModifyTopics(outTopic);
        int partitions = kafkaAdmin.describeTopics(outTopic.name()).get(outTopic.name()).partitions().size();
        TopicPartitionOffset[] replyPartitions = IntStream.range(0, partitions)
                .mapToObj(partition -> new TopicPartitionOffset(outTopic.name(), partition, SeekPosition.END))
                .toArray(TopicPartitionOffset[]::new);
        ConcurrentMessageListenerContainer<String, PostReply> container = factory.createContainer(replyPartitions);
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
        return new KafkaDiscussionClient(template, properties.inTopic(), properties.outTopic());
    }
}
