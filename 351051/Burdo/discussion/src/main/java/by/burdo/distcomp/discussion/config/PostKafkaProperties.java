package by.burdo.distcomp.discussion.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.kafka")
public record PostKafkaProperties(String inTopic, String outTopic, int partitions, int replicas) {
}
