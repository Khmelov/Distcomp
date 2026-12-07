package by.bsuir.task310;

import by.bsuir.discussion.DiscussionApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.web.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.listener.MessageListenerContainer;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.containers.CassandraContainer;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.kafka.ConfluentKafkaContainer;

import java.time.Duration;

import static org.awaitility.Awaitility.await;

@TestConfiguration(proxyBeanMethods = false)
class DiscussionTestConfig {
    @Bean(initMethod = "start", destroyMethod = "stop")
    CassandraContainer<?> discussionCassandra() {
        return new CassandraContainer<>("cassandra:4.1")
                .withEnv("MAX_HEAP_SIZE", "512M")
                .withEnv("HEAP_NEWSIZE", "128M")
                .withStartupTimeout(Duration.ofMinutes(2));
    }

    @Bean(initMethod = "start", destroyMethod = "stop")
    ConfluentKafkaContainer postKafka() {
        return new ConfluentKafkaContainer("confluentinc/cp-kafka:7.6.1")
                .withEnv("KAFKA_GROUP_INITIAL_REBALANCE_DELAY_MS", "0");
    }

    @Bean(initMethod = "start", destroyMethod = "stop")
    GenericContainer<?> redisContainer() {
        return new GenericContainer<>("redis:7.4").withExposedPorts(6379);
    }

    @Bean(destroyMethod = "close")
    DiscussionServer discussionServer(CassandraContainer<?> cassandra, ConfluentKafkaContainer kafka,
                                      GenericContainer<?> redisContainer) {
        var context = new SpringApplicationBuilder(DiscussionApplication.class)
                .run("--spring.config.name=discussion", "--server.port=0",
                        "--app.cassandra.host=" + cassandra.getHost(),
                        "--app.cassandra.port=" + cassandra.getMappedPort(9042),
                        "--spring.kafka.bootstrap-servers=" + kafka.getBootstrapServers(),
                        "--spring.data.redis.host=" + redisContainer.getHost(),
                        "--spring.data.redis.port=" + redisContainer.getMappedPort(6379));
        DiscussionServer server = new DiscussionServer(context);
        try {
            server.awaitAssignment();
            return server;
        } catch (RuntimeException exception) {
            server.close();
            throw exception;
        }
    }

    @Bean
    DynamicPropertyRegistrar discussionEndpoint(DiscussionServer discussion, ConfluentKafkaContainer kafka,
                                                GenericContainer<?> redisContainer) {
        int port = ((WebServerApplicationContext) discussion.context()).getWebServer().getPort();
        return registry -> {
            registry.add("test.discussion-url", () -> "http://localhost:" + port);
            registry.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers);
            registry.add("spring.data.redis.host", redisContainer::getHost);
            registry.add("spring.data.redis.port", () -> redisContainer.getMappedPort(6379));
        };
    }

    record DiscussionServer(ConfigurableApplicationContext context) implements AutoCloseable {
        MessageListenerContainer listener() {
            return context.getBean(KafkaListenerEndpointRegistry.class).getListenerContainer("postCommands");
        }

        void awaitAssignment() {
            await().atMost(Duration.ofSeconds(15)).until(() -> listener().getAssignedPartitions() != null
                    && listener().getAssignedPartitions().size() == 3);
        }

        @Override
        public void close() {
            context.close();
        }
    }
}
