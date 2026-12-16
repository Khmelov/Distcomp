package by.burdo.distcomp.publisher.client;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

@TestConfiguration
public class DiscussionClientTestConfig {

    @Bean
    @Primary
    public DiscussionClient inMemoryDiscussionClient() {
        return new InMemoryDiscussionClient();
    }
}
