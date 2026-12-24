package org.example.discussion.config;

import com.datastax.oss.driver.api.core.CqlSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.net.InetSocketAddress;

@Configuration
public class CassandraConfig {

    @Bean
    public CqlSession cqlSession(
            @Value("${spring.cassandra.contact-points:localhost}") String host,
            @Value("${spring.cassandra.port:9042}") int port,
            @Value("${spring.cassandra.local-datacenter:datacenter1}") String datacenter,
            @Value("${spring.cassandra.keyspace-name:distcomp}") String keyspace
    ) {
        InetSocketAddress address = new InetSocketAddress(host, port);
        try (CqlSession session = CqlSession.builder()
                .addContactPoint(address)
                .withLocalDatacenter(datacenter)
                .build()) {
            session.execute("CREATE KEYSPACE IF NOT EXISTS " + keyspace
                    + " WITH replication = {'class': 'SimpleStrategy', 'replication_factor': 1}");
        }
        return CqlSession.builder()
                .addContactPoint(address)
                .withLocalDatacenter(datacenter)
                .withKeyspace(keyspace)
                .build();
    }
}
