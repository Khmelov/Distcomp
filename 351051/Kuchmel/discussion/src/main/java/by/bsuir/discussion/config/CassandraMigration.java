package by.bsuir.discussion.config;

import com.datastax.oss.driver.api.core.CqlSession;
import liquibase.integration.spring.SpringLiquibase;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

@Configuration
class CassandraMigration {
    @Bean
    SpringLiquibase cassandraLiquibase(CqlSession session, @Value("${app.cassandra.jdbc-url}") String url) {
        session.execute("""
                CREATE KEYSPACE IF NOT EXISTS distcomp
                WITH replication = {'class': 'SimpleStrategy', 'replication_factor': 1}
                """);

        DriverManagerDataSource dataSource = new DriverManagerDataSource();
        dataSource.setDriverClassName("com.ing.data.cassandra.jdbc.CassandraDriver");
        dataSource.setUrl(url);

        SpringLiquibase liquibase = new SpringLiquibase();
        liquibase.setDataSource(dataSource);
        liquibase.setChangeLog("classpath:/db/cassandra/changelog.xml");
        return liquibase;
    }
}
