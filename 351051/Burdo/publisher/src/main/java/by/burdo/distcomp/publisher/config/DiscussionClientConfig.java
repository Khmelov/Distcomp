package by.burdo.distcomp.publisher.config;

import by.burdo.distcomp.publisher.client.DiscussionClient;
import by.burdo.distcomp.publisher.client.RestDiscussionClient;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class DiscussionClientConfig {

    @Bean
    public DiscussionClient discussionClient(RestClient.Builder builder,
                                             @Value("${app.discussion.base-url}") String baseUrl,
                                             ObjectMapper objectMapper) {
        return new RestDiscussionClient(builder, baseUrl, objectMapper);
    }
}
