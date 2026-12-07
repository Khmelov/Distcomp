package by.bsuir.task310.kafka;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.ContainerProperties;
import org.springframework.kafka.listener.KafkaMessageListenerContainer;
import org.springframework.kafka.requestreply.ReplyingKafkaTemplate;

import java.time.Duration;
import java.util.UUID;

@Configuration
class PublisherKafkaConfig {
    static final String REQUEST_TOPIC = "InTopic";
    static final String REPLY_TOPIC = "OutTopic";
    static final Duration REPLY_TIMEOUT = Duration.ofSeconds(1);

    @Bean
    @ConditionalOnProperty(name = "app.kafka.topics.auto-create", matchIfMissing = true)
    KafkaAdmin.NewTopics postTopics(@Value("${app.kafka.partitions}") int partitions,
                                   @Value("${app.kafka.replication-factor}") int replicas) {
        return new KafkaAdmin.NewTopics(
                TopicBuilder.name(REQUEST_TOPIC).partitions(partitions).replicas(replicas).build(),
                TopicBuilder.name(REPLY_TOPIC).partitions(partitions).replicas(replicas).build());
    }

    @Bean
    ReplyingKafkaTemplate<String, String, String> postReplies(
            ProducerFactory<String, String> producerFactory, ConsumerFactory<String, String> consumerFactory,
            @Value("${spring.kafka.listener.auto-startup:true}") boolean autoStartup) {
        ContainerProperties properties = new ContainerProperties(REPLY_TOPIC);
        properties.setGroupId("task340-replies-" + UUID.randomUUID());
        properties.setPollTimeout(100);
        var replies = new KafkaMessageListenerContainer<>(consumerFactory, properties);
        var template = new ReplyingKafkaTemplate<>(producerFactory, replies);
        template.setDefaultReplyTimeout(REPLY_TIMEOUT);
        template.setSharedReplyTopic(true);
        template.setAutoStartup(autoStartup);
        return template;
    }
}
