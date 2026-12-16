package by.burdo.distcomp.publisher.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.default-editor")
public record DefaultEditorProperties(String login, String password, String firstname, String lastname) {
}
