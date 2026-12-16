package by.burdo.distcomp.discussion.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.post-id")
public record PostIdProperties(int blockSize) {
}
