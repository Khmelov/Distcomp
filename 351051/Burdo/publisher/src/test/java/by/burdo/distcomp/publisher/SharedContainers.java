package by.burdo.distcomp.publisher;

import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.kafka.KafkaContainer;

/**
 * Containers started once and shared by every Spring test context of the module.
 */
public final class SharedContainers {

    @ServiceConnection
    public static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @ServiceConnection
    public static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:3.8.1");

    @ServiceConnection(name = "redis")
    public static final GenericContainer<?> REDIS = new GenericContainer<>("redis:7.4-alpine").withExposedPorts(6379);

    static {
        POSTGRES.start();
        KAFKA.start();
        REDIS.start();
    }

    private SharedContainers() {
    }
}
