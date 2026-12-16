package by.burdo.distcomp.discussion.config;

import com.datastax.oss.driver.api.core.CqlSession;
import com.datastax.oss.driver.api.core.CqlSessionBuilder;
import com.ing.data.cassandra.jdbc.CassandraDriver;
import liquibase.integration.spring.SpringLiquibase;
import org.springframework.boot.autoconfigure.cassandra.CassandraConnectionDetails;
import org.springframework.boot.autoconfigure.cassandra.CassandraConnectionDetails.Node;
import org.springframework.boot.autoconfigure.cassandra.CassandraProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;
import org.springframework.jdbc.datasource.SimpleDriverDataSource;

import java.net.InetSocketAddress;

/**
 * Prepares the Cassandra schema before the application session opens: creates the keyspace,
 * which Liquibase cannot do because it connects to the keyspace itself, and then runs the changelog.
 */
@Configuration
public class CassandraSchemaConfig {

    private static final String LIQUIBASE_BEAN = "liquibase";

    @Bean(LIQUIBASE_BEAN)
    public SpringLiquibase liquibase(CassandraConnectionDetails connectionDetails,
                                     CassandraProperties cassandraProperties,
                                     CassandraSchemaProperties schemaProperties) {
        Node node = connectionDetails.getContactPoints().get(0);
        String keyspace = cassandraProperties.getKeyspaceName();
        createKeyspaceIfMissing(node, connectionDetails.getLocalDatacenter(), keyspace,
                schemaProperties.replicationFactor());

        String url = "jdbc:cassandra://%s:%d/%s?localdatacenter=%s&compliancemode=Liquibase"
                .formatted(node.host(), node.port(), keyspace, connectionDetails.getLocalDatacenter());
        SpringLiquibase liquibase = new SpringLiquibase();
        liquibase.setDataSource(new SimpleDriverDataSource(new CassandraDriver(), url));
        liquibase.setChangeLog("classpath:" + schemaProperties.changeLog());
        return liquibase;
    }

    @Bean
    @DependsOn(LIQUIBASE_BEAN)
    public CqlSession cassandraSession(CqlSessionBuilder cqlSessionBuilder) {
        return cqlSessionBuilder.build();
    }

    private static void createKeyspaceIfMissing(Node node, String datacenter, String keyspace,
                                                int replicationFactor) {
        try (CqlSession session = CqlSession.builder()
                .addContactPoint(new InetSocketAddress(node.host(), node.port()))
                .withLocalDatacenter(datacenter)
                .build()) {
            session.execute("CREATE KEYSPACE IF NOT EXISTS %s WITH replication = "
                    .formatted(keyspace)
                    + "{'class': 'SimpleStrategy', 'replication_factor': %d}".formatted(replicationFactor));
        }
    }
}
