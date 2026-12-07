package by.bsuir.discussion.kafka;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
class DiscussionKafkaConfig {
    static final String REQUEST_TOPIC = "InTopic";
    static final String REPLY_TOPIC = "OutTopic";

    @Bean
    KafkaAdmin.NewTopics postTopics(@Value("${app.kafka.partitions}") int partitions,
                                   @Value("${app.kafka.replication-factor}") int replicas) {
        return new KafkaAdmin.NewTopics(
                TopicBuilder.name(REQUEST_TOPIC).partitions(partitions).replicas(replicas).build(),
                TopicBuilder.name(REPLY_TOPIC).partitions(partitions).replicas(replicas).build());
    }

    @Bean
    DefaultErrorHandler postCommandErrors() {
        return new DefaultErrorHandler(new FixedBackOff(1000L, FixedBackOff.UNLIMITED_ATTEMPTS));
    }
}
