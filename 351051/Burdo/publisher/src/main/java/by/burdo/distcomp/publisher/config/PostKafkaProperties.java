package by.burdo.distcomp.publisher.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "app.kafka")
public record PostKafkaProperties(String inTopic, String outTopic, int partitions, int replicas,
                              Duration replyTimeout, Duration startupTimeout) {
}
