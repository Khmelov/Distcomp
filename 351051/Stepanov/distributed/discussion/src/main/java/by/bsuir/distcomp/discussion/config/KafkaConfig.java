package by.bsuir.distcomp.discussion.config;

import by.bsuir.distcomp.discussion.kafka.ModerationMessage;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.support.serializer.JsonSerializer;

import java.util.Map;

/** Настройка топиков и производителя Kafka для модуля discussion. */
@Configuration
public class KafkaConfig {

    @Bean
    public NewTopic inTopic(@Value("${discussion.kafka.in-topic:InTopic}") String name) {
        return TopicBuilder.name(name).partitions(3).replicas(1).build();
    }

    @Bean
    public NewTopic outTopic(@Value("${discussion.kafka.out-topic:OutTopic}") String name) {
        return TopicBuilder.name(name).partitions(3).replicas(1).build();
    }

    @Bean
    public KafkaTemplate<String, ModerationMessage> moderationKafkaTemplate(
            ProducerFactory<String, ModerationMessage> factory) {
        KafkaTemplate<String, ModerationMessage> template = new KafkaTemplate<>(factory);
        template.setProducerListener(null);
        return template;
    }

    @Bean
    public JsonSerializer<ModerationMessage> moderationSerializer() {
        JsonSerializer<ModerationMessage> serializer = new JsonSerializer<>();
        serializer.setAddTypeInfo(false);        // тип не передаётся: модули независимы
        return serializer;
    }

    @Bean
    public Map<String, Object> kafkaTopicNames(
            @Value("${discussion.kafka.in-topic:InTopic}") String in,
            @Value("${discussion.kafka.out-topic:OutTopic}") String out) {
        return Map.of("in", in, "out", out);
    }
}
