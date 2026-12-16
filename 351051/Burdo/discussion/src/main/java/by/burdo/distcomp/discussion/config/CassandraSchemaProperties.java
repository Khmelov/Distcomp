package by.burdo.distcomp.discussion.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.cassandra")
public record CassandraSchemaProperties(int replicationFactor, String changeLog) {
}
