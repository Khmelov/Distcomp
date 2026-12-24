package org.example.publisher;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.config.TopicBuilder;

@SpringBootApplication
public class PublisherApplication {

    public static void main(String[] args) {
        SpringApplication.run(PublisherApplication.class, args);
    }

    @Bean
    public NewTopic inTopic() {
        return TopicBuilder.name("InTopic").partitions(1).replicas(1).build();
    }

    @Bean
    public NewTopic outTopic() {
        return TopicBuilder.name("OutTopic").partitions(1).replicas(1).build();
    }
}
