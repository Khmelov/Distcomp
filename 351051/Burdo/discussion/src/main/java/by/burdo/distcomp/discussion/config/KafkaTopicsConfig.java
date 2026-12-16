package by.burdo.distcomp.discussion.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicsConfig {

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
}
