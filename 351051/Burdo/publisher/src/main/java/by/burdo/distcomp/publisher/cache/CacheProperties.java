package by.burdo.distcomp.publisher.cache;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "app.cache")
public record CacheProperties(String keyPrefix, Duration ttl) {
}
