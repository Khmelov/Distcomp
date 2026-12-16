package by.burdo.distcomp.discussion.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "app.moderation")
public record ModerationProperties(List<String> stopWords) {
}
