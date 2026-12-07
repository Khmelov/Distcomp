package by.bsuir.discussion;

import by.bsuir.discussion.dto.PostState;
import by.bsuir.discussion.kafka.PostCommand;
import by.bsuir.discussion.service.PostService;
import com.datastax.oss.driver.api.core.CqlSession;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.containers.CassandraContainer;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.ConfluentKafkaContainer;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.LongStream;

import static by.bsuir.discussion.kafka.PostCommand.Operation.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(useMainMethod = SpringBootTest.UseMainMethod.ALWAYS)
@AutoConfigureMockMvc
@Testcontainers
class DiscussionTest {
    private static final String POSTS = "/api/v1.0/posts";

    @Container
    private static final CassandraContainer<?> CASSANDRA = new CassandraContainer<>("cassandra:4.1")
            .withEnv("MAX_HEAP_SIZE", "512M")
            .withEnv("HEAP_NEWSIZE", "128M")
            .withStartupTimeout(Duration.ofMinutes(2));

    @Container
    private static final ConfluentKafkaContainer KAFKA = new ConfluentKafkaContainer("confluentinc/cp-kafka:7.6.1")
            .withEnv("KAFKA_GROUP_INITIAL_REBALANCE_DELAY_MS", "0");

    @Container
    private static final GenericContainer<?> REDIS = new GenericContainer<>("redis:7.4").withExposedPorts(6379);

    @DynamicPropertySource
    static void cassandra(DynamicPropertyRegistry registry) {
        registry.add("spring.kafka.bootstrap-servers", KAFKA::getBootstrapServers);
        registry.add("spring.data.redis.host", REDIS::getHost);
        registry.add("spring.data.redis.port", () -> REDIS.getMappedPort(6379));
        registry.add("app.cassandra.host", CASSANDRA::getHost);
        registry.add("app.cassandra.port", () -> CASSANDRA.getMappedPort(9042));
    }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private CqlSession cql;

    @Autowired
    private PostService postService;

    @Autowired
    private KafkaTemplate<String, String> kafka;

    @AfterAll
    static void stopKafkaClients(@Autowired KafkaListenerEndpointRegistry listeners,
                                 @Autowired ProducerFactory<String, String> producers) {
        listeners.stop();
        producers.reset();
    }

    @Test
    void createsReadsUpdatesMovesAndDeletesPost() throws Exception {
        long id = createPost(31);
        var row = cql.execute("SELECT id, content FROM distcomp.tbl_post WHERE country = 'BY' AND issue_id = 31").one();
        assertThat(row).isNotNull();
        assertThat(row.getLong("id")).isEqualTo(id);
        assertThat(row.getString("content")).isEqualTo("Original post");

        mvc.perform(get(POSTS + "/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.issueId").value(31))
                .andExpect(jsonPath("$.country").doesNotExist());
        JsonNode collection = read(mvc.perform(get(POSTS + "/")).andExpect(status().isOk()));
        assertThat(collection.findValues("id").stream().map(JsonNode::asLong)).contains(id);
        mvc.perform(get(POSTS + "/exists").param("issueId", "31")).andExpect(content().string("true"));

        updatePost(id, 31, "Edited post").andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("Edited post"));
        updatePost(id, 32, "Moved post").andExpect(status().isOk())
                .andExpect(jsonPath("$.issueId").value(32));
        mvc.perform(get(POSTS + "/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.issueId").value(32))
                .andExpect(jsonPath("$.content").value("Moved post"));
        mvc.perform(get(POSTS + "/exists").param("issueId", "31")).andExpect(content().string("false"));
        mvc.perform(get(POSTS + "/exists").param("issueId", "32")).andExpect(content().string("true"));

        mvc.perform(delete(POSTS + "/{id}", id)).andExpect(status().isNoContent())
                .andExpect(content().string(""));
        mvc.perform(get(POSTS + "/exists").param("issueId", "32")).andExpect(content().string("false"));
        assertThat(cql.execute("SELECT * FROM distcomp.tbl_post WHERE country = 'BY' AND issue_id = 32").one()).isNull();
        assertThat(cql.execute(cql.prepare("SELECT id FROM distcomp.tbl_post_id WHERE id = ?").bind(id)).one())
                .isNotNull();
        error(mvc.perform(get(POSTS + "/{id}", id)), 40404);
        error(mvc.perform(delete(POSTS + "/{id}", id)), 40404);
        error(updatePost(id, 31, "Missing"), 40404);
    }

    @Test
    void validatesRequestBodiesAndParameters() throws Exception {
        error(updatePost(Long.MAX_VALUE, 41, "x"), 40001);
        error(mvc.perform(put(POSTS).contentType(APPLICATION_JSON).content("{\"issueId\":41,\"content\":\"valid\"}")),
                40001);
        error(mvc.perform(post(POSTS).contentType(APPLICATION_JSON).content("{\"content\":\"valid\"}")), 40001);
        error(mvc.perform(post(POSTS).contentType(APPLICATION_JSON).content("{")), 40002);
        error(mvc.perform(post(POSTS).contentType(APPLICATION_JSON)
                .content("{\"issueId\":\"41\",\"content\":\"valid\"}")), 40002);
        error(mvc.perform(get(POSTS + "/abc")), 40003);
        error(mvc.perform(get(POSTS + "/exists")), 40000);
        error(mvc.perform(patch(POSTS)), 40500);
    }

    @Test
    void reservesDistinctIdsUnderConcurrentCreates() throws Exception {
        try (var executor = Executors.newFixedThreadPool(6)) {
            var results = new ArrayList<Future<Long>>();
            LongStream.range(50, 62).forEach(issueId -> results.add(executor.submit(() -> createPost(issueId))));
            var ids = new HashSet<Long>();
            for (Future<Long> result : results) {
                assertThat(ids.add(result.get())).isTrue();
            }
            assertThat(ids).hasSize(12);
        }
    }

    @Test
    void routesKafkaCommandsAndDoesNotRecreateADeletedPost() throws Exception {
        long id = 34000001L;
        long issueId = 3401L;
        String key = Long.toString(issueId);
        try (var replies = new KafkaConsumer<String, String>(Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers(),
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class,
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class))) {
            var partitions = replies.partitionsFor("OutTopic").stream()
                    .map(partition -> new TopicPartition(partition.topic(), partition.partition())).toList();
            replies.assign(partitions);
            replies.seekToEnd(partitions);
            for (var partition : partitions) {
                replies.position(partition);
            }

            JsonNode reserved = reply(replies, key, new PostCommand(RESERVE, id, issueId, null, null));
            assertThat(reserved.path("result").asBoolean()).isTrue();
            assertThat(reply(replies, null, new PostCommand(LOCATE, id, null, null, null))
                    .path("issueId").asLong()).isEqualTo(issueId);

            var create = new PostCommand(CREATE, id, issueId, "This is SCAM!", PostState.PENDING);
            var first = kafka.send("InTopic", key, json.writeValueAsString(create)).get(5, TimeUnit.SECONDS);
            JsonNode found = reply(replies, key, new PostCommand(GET, id, issueId, null, null));
            assertThat(found.path("post").path("state").asText()).isEqualTo("DELCINE");
            assertThat(reply(replies, key, new PostCommand(EXISTS, null, issueId, null, null))
                    .path("result").asBoolean()).isTrue();
            assertThat(reply(replies, null, new PostCommand(LIST, null, null, null, null))
                    .path("posts").findValues("id").stream().map(JsonNode::asLong)).contains(id);
            JsonNode updated = reply(replies, key, new PostCommand(UPDATE, id, issueId, "Normal", null));
            assertThat(updated.path("post").path("state").asText()).isEqualTo("APPROVE");
            assertThat(reply(replies, key, new PostCommand(DELETE, id, issueId, null, null))
                    .path("result").asBoolean()).isTrue();

            var duplicate = kafka.send("InTopic", key, json.writeValueAsString(create)).get(5, TimeUnit.SECONDS);
            assertThat(duplicate.getRecordMetadata().partition()).isEqualTo(first.getRecordMetadata().partition());
            assertThat(reply(replies, key, new PostCommand(GET, id, issueId, null, null))
                    .path("errorCode").asInt()).isEqualTo(40404);
            assertThat(reply(replies, "wrong-key", new PostCommand(RESERVE, id, issueId, null, null))
                    .path("errorCode").asInt()).isEqualTo(40001);
            assertThat(reply(replies, key, new PostCommand(RESERVE, id, issueId, null, null))
                    .path("result").asBoolean()).isFalse();
        }
    }

    @Test
    void readsPreTask340PostsAndProtectsTheirIds() throws Exception {
        long id = 34000002L;
        cql.execute("""
                INSERT INTO distcomp.tbl_post (country, issue_id, id, content)
                VALUES ('BY', 3402, 34000002, 'Saved before moderation')
                """);
        try {
            mvc.perform(get(POSTS + "/{id}", id)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.state").value("APPROVE"));
            assertThat(postService.reserveId(id, 3403)).isFalse();
        } finally {
            mvc.perform(delete(POSTS + "/{id}", id)).andExpect(status().isNoContent());
        }
    }

    private JsonNode reply(KafkaConsumer<String, String> consumer, String key, PostCommand command) throws Exception {
        var request = new ProducerRecord<>("InTopic", key, json.writeValueAsString(command));
        byte[] correlation = UUID.randomUUID().toString().getBytes(StandardCharsets.UTF_8);
        request.headers().add(KafkaHeaders.CORRELATION_ID, correlation);
        kafka.send(request).get(5, TimeUnit.SECONDS);
        long deadline = System.nanoTime() + Duration.ofSeconds(8).toNanos();
        while (System.nanoTime() < deadline) {
            for (var record : consumer.poll(Duration.ofMillis(100))) {
                var header = record.headers().lastHeader(KafkaHeaders.CORRELATION_ID);
                if (header != null && Arrays.equals(correlation, header.value())) {
                    return json.readTree(record.value());
                }
            }
        }
        throw new AssertionError("No matching Kafka reply for " + command.operation());
    }

    private long createPost(long issueId) throws Exception {
        JsonNode response = read(mvc.perform(post(POSTS).contentType(APPLICATION_JSON)
                .content(json.writeValueAsBytes(Map.of("id", 1, "issueId", issueId, "content", "Original post"))))
                .andExpect(status().isCreated()));
        long id = response.path("id").asLong();
        assertThat(id).isGreaterThan(1);
        return id;
    }

    private ResultActions updatePost(long id, long issueId, String content) throws Exception {
        return mvc.perform(put(POSTS + "/").contentType(APPLICATION_JSON)
                .content(json.writeValueAsBytes(Map.of("id", id, "issueId", issueId, "content", content))));
    }

    private JsonNode read(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsByteArray());
    }

    private void error(ResultActions result, int code) throws Exception {
        result.andExpect(status().is(code / 100)).andExpect(jsonPath("$.errorCode").value(code))
                .andExpect(jsonPath("$.errorMessage").isNotEmpty());
        assertThat(read(result).size()).isEqualTo(2);
    }
}
