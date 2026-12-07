package by.bsuir.task310;

import by.bsuir.task310.cache.CacheAside;
import by.bsuir.task310.cache.CacheRegion;
import com.datastax.oss.driver.api.core.CqlSession;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.client.RestClient;

import org.testcontainers.containers.GenericContainer;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.cassandra.CassandraAutoConfiguration")
@AutoConfigureMockMvc
@Import({PostgresTestConfig.class, DiscussionTestConfig.class})
class RestApiTest {
    private static final String API = "/api/v1.0/";
    private static final long MISSING_ID = Long.MAX_VALUE;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private StringRedisTemplate redis;

    @Autowired
    private GenericContainer<?> redisContainer;

    @Autowired
    private CacheAside cache;

    @Autowired
    private DiscussionTestConfig.DiscussionServer discussionServer;

    @Value("${test.discussion-url}")
    private String discussionUrl;

    @ParameterizedTest
    @ValueSource(strings = {"users", "issues", "tags", "posts"})
    void crud(String resource) throws Exception {
        String path = API + resource;
        CacheRegion region = CacheRegion.valueOf(resource.substring(0, resource.length() - 1).toUpperCase(java.util.Locale.ROOT));
        ObjectNode body = validBody(resource);
        body.put("id", MISSING_ID);
        if (resource.equals("issues")) {
            body.put("created", "2000-01-01T00:00:00Z").put("modified", "2000-01-01T00:00:00Z");
        }
        JsonNode created = read(send(post(path + "/"), body).andExpect(status().isCreated()));
        long id = created.path("id").asLong();
        assertThat(id).isPositive().isNotEqualTo(MISSING_ID);
        body.put("id", id);
        assertThat(redis.hasKey(region.itemKey(id))).isFalse();

        Instant createdAt = null;
        if (resource.equals("issues")) {
            createdAt = Instant.parse(created.path("created").asText());
            assertThat(createdAt).isAfter(Instant.parse("2000-01-01T00:00:00Z"));
            assertThat(Instant.parse(created.path("modified").asText())).isEqualTo(createdAt);
            body.set("created", created.get("created"));
            body.set("modified", created.get("modified"));
        }
        if (resource.equals("posts")) {
            body.put("state", "PENDING");
        }
        assertThat(created).isEqualTo(json.readTree(json.writeValueAsBytes(body)));
        if (resource.equals("posts")) {
            body.put("state", "APPROVE");
        }
        JsonNode stored = json.readTree(json.writeValueAsBytes(body));
        assertThat(read(mvc.perform(get(path + "/{id}", id)).andExpect(status().isOk()))).isEqualTo(stored);
        if (region == CacheRegion.POST) {
            mvc.perform(get(path + "/{id}", id)).andExpect(status().isOk());
        }

        JsonNode collection = read(mvc.perform(get(path + "/")).andExpect(status().isOk()));
        assertThat(collection.isArray()).isTrue();
        assertThat(collection).contains(stored);
        assertThat(redis.hasKey(region.itemKey(id))).isTrue();
        assertThat(redis.getExpire(region.itemKey(id))).isBetween(1L, 300L);
        assertThat(redis.hasKey(region.collectionKey())).isTrue();

        switch (resource) {
            case "users" -> body.put("firstname", "Updated");
            case "tags" -> body.put("name", "edited-" + token());
            case "issues", "posts" -> body.put("content", "Updated content");
            default -> throw new IllegalArgumentException(resource);
        }
        JsonNode updated = read(send(put(path + "/"), body).andExpect(status().isOk()));
        assertThat(redis.hasKey(region.itemKey(id))).isFalse();
        assertThat(redis.hasKey(region.collectionKey())).isFalse();
        if (resource.equals("issues")) {
            assertThat(Instant.parse(updated.path("created").asText())).isEqualTo(createdAt);
            assertThat(Instant.parse(updated.path("modified").asText())).isAfter(createdAt);
            body.set("modified", updated.get("modified"));
        }
        assertThat(updated).isEqualTo(json.readTree(json.writeValueAsBytes(body)));
        assertThat(read(mvc.perform(get(path + "/{id}", id)).andExpect(status().isOk()))).isEqualTo(updated);

        mvc.perform(delete(path + "/{id}", id)).andExpect(status().isNoContent())
                .andExpect(content().string(""));
        assertThat(redis.hasKey(region.itemKey(id))).isFalse();
        assertThat(read(mvc.perform(get(path)).andExpect(status().isOk()))).doesNotContain(updated);
        expectError(mvc.perform(get(path + "/{id}", id)), notFoundCode(resource));
    }

    @ParameterizedTest
    @MethodSource("lengthCases")
    void checksStringLengths(String resource, String field, int length, boolean valid) throws Exception {
        ObjectNode body = validBody(resource).put(field, "x".repeat(length));
        ResultActions result = send(post(API + resource), body);
        if (valid) {
            result.andExpect(status().isCreated()).andExpect(jsonPath("$." + field).value(body.get(field).asText()));
            long id = read(result).path("id").asLong();
            mvc.perform(delete(API + resource + "/{id}", id)).andExpect(status().isNoContent());
        } else {
            expectError(result, 40001);
            result.andExpect(jsonPath("$.errorMessage").value(org.hamcrest.Matchers.containsString(field)));
        }
    }

    @ParameterizedTest
    @MethodSource("requiredFields")
    void requiresFieldsOnCreateAndUpdate(String resource, String field) throws Exception {
        String path = API + resource;
        ObjectNode body = validBody(resource);
        long id = create(resource, body).path("id").asLong();
        body.put("id", id);
        body.remove(field);
        expectError(send(post(path), body), 40001);
        expectError(send(put(path), body), 40001);
        body.putNull(field);
        expectError(send(post(path), body), 40001);
        expectError(send(put(path), body), 40001);
    }

    @ParameterizedTest
    @ValueSource(strings = {"users", "issues", "tags", "posts"})
    void rejectsMissingIdsAndWrongInputTypes(String resource) throws Exception {
        String path = API + resource;
        ObjectNode body = validBody(resource);
        expectError(send(put(path), body), 40001);
        expectError(send(put(path), body.put("id", MISSING_ID)), notFoundCode(resource));
        expectError(mvc.perform(get(path + "/{id}", MISSING_ID)), notFoundCode(resource));
        expectError(mvc.perform(delete(path + "/{id}", MISSING_ID)), notFoundCode(resource));
        expectError(mvc.perform(get(path + "/text")), 40003);
        expectError(mvc.perform(delete(path + "/1.5")), 40003);
        expectError(mvc.perform(post(path).contentType(APPLICATION_JSON).content("{")), 40002);
        expectError(send(put(path), body.put("id", "1")), 40002);
    }

    @ParameterizedTest
    @MethodSource("uniqueFields")
    void checksUniquenessOnCreateAndUpdate(String resource, String field, int postCode, int putCode) throws Exception {
        String path = API + resource;
        ObjectNode first = validBody(resource);
        long firstId = create(resource, first).path("id").asLong();
        expectError(send(post(path), first), postCode);

        ObjectNode second = validBody(resource);
        long secondId = create(resource, second).path("id").asLong();
        expectError(send(put(path), second.deepCopy().put("id", secondId).set(field, first.get(field))), putCode);
        assertThat(read(mvc.perform(get(path + "/{id}", secondId)).andExpect(status().isOk())).get(field))
                .isEqualTo(second.get(field));
        send(put(path), first.put("id", firstId)).andExpect(status().isOk());
    }

    @ParameterizedTest
    @MethodSource("foreignKeys")
    void checksForeignKeysOnCreateAndUpdate(String resource, String field, int code) throws Exception {
        ObjectNode body = validBody(resource);
        long id = create(resource, body).path("id").asLong();
        long originalParent = body.path(field).asLong();
        String path = API + resource;
        expectError(send(post(path), body.put(field, MISSING_ID)), code);
        expectError(send(put(path), body.put("id", id)), code);
        mvc.perform(get(path + "/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$." + field).value(originalParent));

        long newParent = resource.equals("posts")
                ? create("issues", validBody("issues")).path("id").asLong()
                : create("users", validBody("users")).path("id").asLong();
        send(put(path), body.put(field, newParent)).andExpect(status().isOk())
                .andExpect(jsonPath("$." + field).value(newParent));
    }

    @Test
    void publisherAndDiscussionReadTheSamePost() throws Exception {
        JsonNode issue = create("issues", validBody("issues"));
        long issueId = issue.path("id").asLong();
        ObjectNode body = json.createObjectNode().put("issueId", issueId).put("content", "Cross-service post");
        JsonNode post = create("posts", body);
        long postId = post.path("id").asLong();
        var discussion = RestClient.create(discussionUrl);
        JsonNode moderated = read(mvc.perform(get(API + "posts/{id}", postId)).andExpect(status().isOk()));
        assertThat(discussion.get().uri(API + "posts/{id}", postId).retrieve().body(JsonNode.class))
                .isEqualTo(moderated);
        expectError(mvc.perform(delete(API + "issues/{id}", issueId)), 40912);
        mvc.perform(delete(API + "posts/{id}", postId)).andExpect(status().isNoContent());
        mvc.perform(delete(API + "issues/{id}", issueId)).andExpect(status().isNoContent());
    }

    @Test
    void createsPendingThenModeratesAndStoresInCassandra() throws Exception {
        long issueId = create("issues", validBody("issues")).path("id").asLong();
        ObjectNode body = json.createObjectNode().put("issueId", issueId)
                .put("content", "Пример: СПАМ!").put("state", "APPROVE");
        JsonNode pending = create("posts", body);
        assertThat(pending.path("state").asText()).isEqualTo("PENDING");
        long id = pending.path("id").asLong();
        mvc.perform(get(API + "posts/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("DELCINE"));

        var cql = discussionServer.context().getBean(CqlSession.class);
        var persisted = cql.execute(cql.prepare("""
                SELECT state, content FROM distcomp.tbl_post
                WHERE country = 'BY' AND issue_id = ? AND id = ?
                """).bind(issueId, id)).one();
        assertThat(persisted).isNotNull();
        assertThat(persisted.getString("state")).isEqualTo("DELCINE");

        body.put("id", id).put("content", "A note about spammer software").put("state", "DELCINE");
        send(put(API + "posts"), body).andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("APPROVE"));
    }

    @Test
    void correlatesParallelRepliesAndSharesIdsWithDirectRest() throws Exception {
        long issueId = create("issues", validBody("issues")).path("id").asLong();
        var discussion = RestClient.create(discussionUrl);
        ObjectNode payload = json.createObjectNode().put("issueId", issueId).put("content", "Direct post");
        JsonNode direct = discussion.post().uri(API + "posts").body(payload).retrieve().body(JsonNode.class);
        assertThat(direct).isNotNull();
        var ids = new HashSet<Long>();
        ids.add(direct.path("id").asLong());

        try (var executor = Executors.newFixedThreadPool(5)) {
            var results = new ArrayList<Future<Long>>();
            for (int i = 0; i < 10; i++) {
                String text = "Parallel post " + i;
                results.add(executor.submit(() -> {
                    JsonNode pending = create("posts", payload.deepCopy().put("content", text));
                    long id = pending.path("id").asLong();
                    mvc.perform(get(API + "posts/{id}", id)).andExpect(status().isOk())
                            .andExpect(jsonPath("$.content").value(text))
                            .andExpect(jsonPath("$.state").value("APPROVE"));
                    return id;
                }));
            }
            for (var result : results) {
                assertThat(ids.add(result.get())).isTrue();
            }
        }
        assertThat(ids).hasSize(11);
    }

    @Test
    void warmPostBypassesKafkaWhileColdReadTimesOut() throws Exception {
        long issueId = create("issues", validBody("issues")).path("id").asLong();
        long id = create("posts", json.createObjectNode().put("issueId", issueId).put("content", "Cached post"))
                .path("id").asLong();
        mvc.perform(get(API + "posts/{id}", id)).andExpect(status().isOk());
        mvc.perform(get(API + "posts/{id}", id)).andExpect(status().isOk());
        assertThat(redis.hasKey(CacheRegion.POST.itemKey(id))).isTrue();
        var listener = discussionServer.listener();
        listener.stop();
        try {
            mvc.perform(get(API + "posts/{id}", id)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.content").value("Cached post"));
            expectError(mvc.perform(get(API + "posts/{id}", MISSING_ID)), 50401);
        } finally {
            listener.start();
            discussionServer.awaitAssignment();
        }
    }

    @Test
    void userCacheHitDoesNotReadPostgres() throws Exception {
        long id = create("users", validBody("users")).path("id").asLong();
        String key = CacheRegion.USER.itemKey(id);
        mvc.perform(get(API + "users/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.firstname").value("Ed"));
        jdbc.update("UPDATE distcomp.tbl_user SET firstname = ? WHERE id = ?", "ReadFromDb", id);

        mvc.perform(get(API + "users/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.firstname").value("Ed"));
        redis.delete(key);
        mvc.perform(get(API + "users/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.firstname").value("ReadFromDb"));
        assertThat((String) redis.opsForHash().get(key, "payload")).contains("ReadFromDb");
        mvc.perform(delete(API + "users/{id}", id)).andExpect(status().isNoContent());
    }

    @Test
    void redisOutageDoesNotPreventUpdatingOrReadingAUser() throws Exception {
        ObjectNode body = validBody("users");
        long id = create("users", body).path("id").asLong();
        String key = CacheRegion.USER.itemKey(id);
        mvc.perform(get(API + "users/{id}", id)).andExpect(status().isOk());
        assertThat(redis.hasKey(key)).isTrue();

        assertThat(redisContainer.execInContainer("redis-cli", "CLIENT", "PAUSE", "1500", "ALL").getExitCode())
                .isZero();
        send(put(API + "users"), body.put("id", id).put("firstname", "WhileRedisPaused"))
                .andExpect(status().isOk());
        mvc.perform(get(API + "users/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.firstname").value("WhileRedisPaused"));

        await().atMost(Duration.ofSeconds(6)).ignoreExceptions().untilAsserted(() -> {
            mvc.perform(get(API + "users/{id}", id)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.firstname").value("WhileRedisPaused"));
            assertThat((String) redis.opsForHash().get(key, "payload")).contains("WhileRedisPaused");
        });
        mvc.perform(delete(API + "users/{id}", id)).andExpect(status().isNoContent());
    }

    @Test
    void invalidationDoesNotAllowAnOlderReadToRefillTheCache() throws Exception {
        long id = Long.MAX_VALUE - 1;
        String key = CacheRegion.USER.itemKey(id);
        CountDownLatch reading = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        try (var executor = Executors.newSingleThreadExecutor()) {
            var stale = executor.submit(() -> cache.item(CacheRegion.USER, id, String.class, () -> {
                reading.countDown();
                try {
                    if (!release.await(5, TimeUnit.SECONDS)) {
                        throw new AssertionError("Reader was not released");
                    }
                    return "old snapshot";
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    throw new AssertionError(exception);
                }
            }));
            try {
                assertThat(reading.await(5, TimeUnit.SECONDS)).isTrue();
                cache.invalidateAfterCommit(CacheRegion.USER, id);
            } finally {
                release.countDown();
            }
            assertThat(stale.get()).isEqualTo("old snapshot");
            assertThat(redis.hasKey(key)).isFalse();
            assertThat(cache.item(CacheRegion.USER, id, String.class, () -> "new snapshot"))
                    .isEqualTo("new snapshot");
        } finally {
            cache.invalidateAfterCommit(CacheRegion.USER, id);
        }
    }

    @Test
    void firstPostReadRetriesWhenModerationInvalidatesItsCacheSnapshot() {
        long id = Long.MAX_VALUE - 2;
        String key = CacheRegion.POST.itemKey(id);
        var loads = new java.util.concurrent.atomic.AtomicInteger();
        try {
            String result = cache.item(CacheRegion.POST, id, String.class, () -> {
                if (loads.incrementAndGet() == 1) {
                    cache.invalidateAfterCommit(CacheRegion.POST, id);
                    return "stale snapshot";
                }
                return "moderated snapshot";
            });
            assertThat(result).isEqualTo("moderated snapshot");
            assertThat(loads.get()).isEqualTo(2);
            assertThat((String) redis.opsForHash().get(key, "payload")).contains("moderated snapshot");
        } finally {
            cache.invalidateAfterCommit(CacheRegion.POST, id);
        }
    }

    @Test
    void issueTagChangesInvalidateTagItemsAndCollection() throws Exception {
        String oldTag = "old-" + token();
        String newTag = "new-" + token();
        mvc.perform(get(API + "tags")).andExpect(status().isOk());
        assertThat(redis.hasKey(CacheRegion.TAG.collectionKey())).isTrue();

        ObjectNode issue = validBody("issues");
        issue.putArray("tags").add(oldTag);
        long issueId = create("issues", issue).path("id").asLong();
        assertThat(redis.hasKey(CacheRegion.TAG.collectionKey())).isFalse();
        JsonNode tags = read(mvc.perform(get(API + "tags")).andExpect(status().isOk()));
        long tagId = StreamSupport.stream(tags.spliterator(), false)
                .filter(tag -> tag.path("name").asText().equals(oldTag))
                .findFirst().orElseThrow().path("id").asLong();
        mvc.perform(get(API + "tags/{id}", tagId)).andExpect(status().isOk());

        issue.put("id", issueId).putArray("tags").add(newTag);
        send(put(API + "issues"), issue).andExpect(status().isOk());
        assertThat(redis.hasKey(CacheRegion.TAG.itemKey(tagId))).isFalse();
        assertThat(redis.hasKey(CacheRegion.TAG.collectionKey())).isFalse();
        expectError(mvc.perform(get(API + "tags/{id}", tagId)), 40403);
        JsonNode changedTags = read(mvc.perform(get(API + "tags")).andExpect(status().isOk()));
        assertThat(changedTags.findValuesAsText("name")).contains(newTag).doesNotContain(oldTag);
    }

    @Test
    void moderationPublisherPutAndDirectDeleteInvalidatePublisherCache() throws Exception {
        long issueId = create("issues", validBody("issues")).path("id").asLong();
        mvc.perform(get(API + "posts")).andExpect(status().isOk());
        assertThat(redis.hasKey(CacheRegion.POST.collectionKey())).isTrue();

        ObjectNode post = json.createObjectNode().put("issueId", issueId).put("content", "It is spam");
        JsonNode pending = create("posts", post);
        long id = pending.path("id").asLong();
        String key = CacheRegion.POST.itemKey(id);
        assertThat(pending.path("state").asText()).isEqualTo("PENDING");
        assertThat(redis.hasKey(key)).isFalse();
        mvc.perform(get(API + "posts/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("DELCINE"));
        mvc.perform(get(API + "posts/{id}", id)).andExpect(status().isOk());
        assertThat((String) redis.opsForHash().get(key, "payload")).contains("DELCINE").doesNotContain("PENDING");
        assertThat(read(mvc.perform(get(API + "posts")).andExpect(status().isOk()))
                .findValues("id").stream().map(JsonNode::asLong)).contains(id);

        send(put(API + "posts"), post.put("id", id).put("content", "Good morning"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.state").value("APPROVE"));
        assertThat(redis.hasKey(key)).isFalse();
        assertThat(redis.hasKey(CacheRegion.POST.collectionKey())).isFalse();
        mvc.perform(get(API + "posts/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("APPROVE"));
        RestClient.create(discussionUrl).delete().uri(API + "posts/{id}", id).retrieve().toBodilessEntity();
        assertThat(redis.hasKey(key)).isFalse();
        expectError(mvc.perform(get(API + "posts/{id}", id)), 40404);
        assertThat(redis.hasKey(key)).isFalse();
    }

    @Test
    void directDiscussionPutKeepsCachedPostAndPublisherDoesNotUseKafka() throws Exception {
        long issueId = create("issues", validBody("issues")).path("id").asLong();
        String original = "forRedisContent522";
        String changed = "cassandraDirectWrite5360";
        ObjectNode post = json.createObjectNode().put("issueId", issueId).put("content", original);
        long id = create("posts", post).path("id").asLong();
        String key = CacheRegion.POST.itemKey(id);
        mvc.perform(get(API + "posts/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value(original));
        assertThat((String) redis.opsForHash().get(key, "payload")).contains(original);

        var discussion = RestClient.create(discussionUrl);
        JsonNode updated = discussion.put().uri(API + "posts")
                .body(post.put("id", id).put("content", changed)).retrieve().body(JsonNode.class);
        assertThat(updated.path("content").asText()).isEqualTo(changed);
        assertThat((String) redis.opsForHash().get(key, "payload")).contains(original);

        var listener = discussionServer.listener();
        listener.stop();
        try {
            mvc.perform(get(API + "posts/{id}", id)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.content").value(original));
            JsonNode direct = discussion.get().uri(API + "posts/{id}", id).retrieve().body(JsonNode.class);
            assertThat(direct.path("content").asText()).isEqualTo(changed);
        } finally {
            listener.start();
            discussionServer.awaitAssignment();
        }
    }

    @Test
    void rejectsDeletingParentsWithChildren() throws Exception {
        ObjectNode issue = validBody("issues");
        long userId = issue.path("userId").asLong();
        long issueId = create("issues", issue).path("id").asLong();
        long postId = create("posts", json.createObjectNode().put("issueId", issueId)
                .put("content", "Linked post")).path("id").asLong();

        expectError(mvc.perform(delete(API + "users/{id}", userId)), 40911);
        expectError(mvc.perform(delete(API + "issues/{id}", issueId)), 40912);
        mvc.perform(get(API + "posts/{id}", postId)).andExpect(status().isOk());
        mvc.perform(delete(API + "posts/{id}", postId)).andExpect(status().isNoContent());
        mvc.perform(delete(API + "issues/{id}", issueId)).andExpect(status().isNoContent());
        mvc.perform(delete(API + "users/{id}", userId)).andExpect(status().isNoContent());
    }

    @Test
    void createsThreeTagsAndLinksDespiteRepeatedNames() throws Exception {
        String suffix = token();
        String red = "red-" + suffix;
        String green = "green-" + suffix;
        String blue = "blue-" + suffix;
        ObjectNode body = validBody("issues");
        body.putArray("tags").add(red).add(green).add(blue).add(red);
        JsonNode issue = create("issues", body);

        assertThat(issue.has("tags")).isFalse();
        assertThat(linkedTags(issue.path("id").asLong())).containsExactlyInAnyOrder(red, green, blue);
        assertThat(tagCount(red)).isEqualTo(1);
        assertThat(tagCount(green)).isEqualTo(1);
        assertThat(tagCount(blue)).isEqualTo(1);
    }

    @Test
    void deletingIssueRemovesOnlyTagsThatAreNoLongerUsed() throws Exception {
        String shared = "shared-" + token();
        String exclusive = "private-" + token();
        long sharedId = create("tags", json.createObjectNode().put("name", shared)).path("id").asLong();

        ObjectNode first = validBody("issues");
        first.putArray("tags").add(shared).add(exclusive);
        long firstId = create("issues", first).path("id").asLong();
        ObjectNode second = validBody("issues");
        second.putArray("tags").add(shared);
        long secondId = create("issues", second).path("id").asLong();

        assertThat(tagCount(shared)).isEqualTo(1);
        assertThat(linkedTags(firstId)).containsExactlyInAnyOrder(shared, exclusive);
        assertThat(linkedTags(secondId)).containsExactly(shared);
        expectError(mvc.perform(delete(API + "tags/{id}", sharedId)), 40913);

        mvc.perform(delete(API + "issues/{id}", firstId)).andExpect(status().isNoContent());
        assertThat(linkedTags(firstId)).isEmpty();
        assertThat(tagCount(exclusive)).isZero();
        assertThat(linkedTags(secondId)).containsExactly(shared);
        mvc.perform(get(API + "tags/{id}", sharedId)).andExpect(status().isOk());

        mvc.perform(delete(API + "issues/{id}", secondId)).andExpect(status().isNoContent());
        assertThat(linkedTags(secondId)).isEmpty();
        assertThat(tagCount(shared)).isZero();
    }

    @Test
    void updatesIssueTagsOnlyWhenAListIsSupplied() throws Exception {
        String original = "original-" + token();
        String replacement = "new-" + token();
        ObjectNode body = validBody("issues");
        body.putArray("tags").add(original);
        long id = create("issues", body).path("id").asLong();

        body.put("id", id).remove("tags");
        send(put(API + "issues"), body).andExpect(status().isOk());
        assertThat(linkedTags(id)).containsExactly(original);

        body.putArray("tags").add(replacement).add(replacement);
        send(put(API + "issues"), body).andExpect(status().isOk());
        assertThat(linkedTags(id)).containsExactly(replacement);
        assertThat(tagCount(original)).isZero();

        body.putArray("tags");
        send(put(API + "issues"), body).andExpect(status().isOk());
        assertThat(linkedTags(id)).isEmpty();
        assertThat(tagCount(replacement)).isZero();
    }

    @Test
    void concurrentIssuesReuseTheSameNewTag() throws Exception {
        String name = "concurrent-" + token();
        ObjectNode first = validBody("issues");
        ObjectNode second = validBody("issues");
        first.putArray("tags").add(name);
        second.putArray("tags").add(name);
        CountDownLatch start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var firstIssue = executor.submit(() -> {
                start.await();
                return create("issues", first).path("id").asLong();
            });
            var secondIssue = executor.submit(() -> {
                start.await();
                return create("issues", second).path("id").asLong();
            });
            start.countDown();
            assertThat(linkedTags(firstIssue.get())).containsExactly(name);
            assertThat(linkedTags(secondIssue.get())).containsExactly(name);
            assertThat(tagCount(name)).isEqualTo(1);
        }
    }

    @Test
    void createsIssueWithoutTags() throws Exception {
        long id = create("issues", validBody("issues")).path("id").asLong();
        assertThat(linkedTags(id)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 32, 33})
    void validatesTagNameLengths(int length) throws Exception {
        ObjectNode body = validBody("issues");
        String name = "x".repeat(length);
        body.putArray("tags").add(name);
        if (length == 2 || length == 32) {
            long id = create("issues", body).path("id").asLong();
            assertThat(linkedTags(id)).containsExactly(name);
            mvc.perform(delete(API + "issues/{id}", id)).andExpect(status().isNoContent());
        } else {
            expectError(send(post(API + "issues"), body), 40001);
            assertThat(tagCount(name)).isZero();
        }
    }

    @Test
    void rejectsNullTagNameBeforeWritingAnyTags() throws Exception {
        ObjectNode body = validBody("issues");
        String name = "valid-" + token();
        body.putArray("tags").add(name).addNull();
        expectError(send(post(API + "issues"), body), 40001);
        assertThat(tagCount(name)).isZero();
    }

    private List<String> linkedTags(long issueId) {
        return jdbc.queryForList("""
                SELECT tag.name FROM distcomp.tbl_issue_tag link
                JOIN distcomp.tbl_tag tag ON tag.id = link.tag_id
                WHERE link.issue_id = ?
                """, String.class, issueId);
    }

    private int tagCount(String name) {
        return jdbc.queryForObject("SELECT count(*) FROM distcomp.tbl_tag WHERE name = ?", Integer.class, name);
    }

    @ParameterizedTest
    @ValueSource(strings = {"users", "issues"})
    void permitsOnlyOneConcurrentCreateWithTheSameUniqueValue(String resource) throws Exception {
        String body = json.writeValueAsString(validBody(resource));
        int code = resource.equals("users") ? 40301 : 40302;
        int requests = 8;
        CountDownLatch start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(requests)) {
            var results = new ArrayList<java.util.concurrent.Future<Integer>>();
            for (int i = 0; i < requests; i++) {
                results.add(executor.submit(() -> {
                    start.await();
                    ResultActions result = mvc.perform(post(API + resource).contentType(APPLICATION_JSON).content(body));
                    int status = result.andReturn().getResponse().getStatus();
                    if (status == 403) {
                        expectError(result, code);
                    }
                    return status;
                }));
            }
            start.countDown();
            List<Integer> statuses = new ArrayList<>();
            for (var result : results) {
                statuses.add(result.get());
            }
            assertThat(statuses).hasSize(requests).containsOnly(201, 403);
            assertThat(statuses.stream().filter(status -> status == 201).count()).isEqualTo(1);
        }
    }

    @Test
    void rejectsJsonWithWrongFieldTypesOrTrailingContent() throws Exception {
        expectError(send(post(API + "tags"), json.createObjectNode().put("name", 123)), 40002);
        expectError(send(post(API + "posts"), validBody("posts").put("issueId", 1.5)), 40002);
        expectError(mvc.perform(post(API + "tags").contentType(APPLICATION_JSON)
                .content("{\"name\":\"valid\"} {}")), 40002);
        expectError(mvc.perform(post(API + "tags").contentType(APPLICATION_JSON).content("null")), 40002);
    }

    @Test
    void usesTheErrorFormatForUnsupportedRequests() throws Exception {
        expectError(mvc.perform(patch(API + "tags")), 40500);
        expectError(mvc.perform(get(API + "unknown")), 40400);
        expectError(mvc.perform(post(API + "tags").contentType("text/plain").content("text")), 41500);
    }

    private ObjectNode validBody(String resource) throws Exception {
        ObjectNode body = json.createObjectNode();
        return switch (resource) {
            case "users" -> body.put("login", "user-" + token()).put("password", "sample-password")
                    .put("firstname", "Ed").put("lastname", "Example");
            case "issues" -> body.put("userId", create("users", validBody("users")).path("id").asLong())
                    .put("title", "issue-" + token()).put("content", "Issue content");
            case "tags" -> body.put("name", "tag-" + token());
            case "posts" -> body.put("issueId", create("issues", validBody("issues")).path("id").asLong())
                    .put("content", "Post content");
            default -> throw new IllegalArgumentException(resource);
        };
    }

    private JsonNode create(String resource, ObjectNode body) throws Exception {
        return read(send(post(API + resource), body).andExpect(status().isCreated()));
    }

    private ResultActions send(MockHttpServletRequestBuilder request, ObjectNode body) throws Exception {
        return mvc.perform(request.contentType(APPLICATION_JSON).content(json.writeValueAsBytes(body)));
    }

    private JsonNode read(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsByteArray());
    }

    private void expectError(ResultActions result, int code) throws Exception {
        result.andExpect(status().is(code / 100)).andExpect(jsonPath("$.errorCode").value(code))
                .andExpect(jsonPath("$.errorMessage").isNotEmpty());
        assertThat(read(result).size()).isEqualTo(2);
    }

    private static String token() {
        return UUID.randomUUID().toString().substring(0, 16);
    }

    private static int notFoundCode(String resource) {
        return switch (resource) {
            case "users" -> 40401;
            case "issues" -> 40402;
            case "tags" -> 40403;
            case "posts" -> 40404;
            default -> throw new IllegalArgumentException(resource);
        };
    }

    private static Stream<Arguments> lengthCases() {
        return Stream.of(
                lengths("users", "login", 2, 64),
                lengths("users", "password", 8, 128),
                lengths("users", "firstname", 2, 64),
                lengths("users", "lastname", 2, 64),
                lengths("issues", "title", 2, 64),
                lengths("issues", "content", 4, 2048),
                lengths("tags", "name", 2, 32),
                lengths("posts", "content", 2, 2048)
        ).flatMap(cases -> cases);
    }

    private static Stream<Arguments> lengths(String resource, String field, int min, int max) {
        return Stream.of(Arguments.of(resource, field, min - 1, false),
                Arguments.of(resource, field, min, true),
                Arguments.of(resource, field, max, true),
                Arguments.of(resource, field, max + 1, false));
    }

    private static Stream<Arguments> requiredFields() {
        return Stream.of(
                Arguments.of("users", "login"), Arguments.of("users", "password"),
                Arguments.of("users", "firstname"), Arguments.of("users", "lastname"),
                Arguments.of("issues", "userId"), Arguments.of("issues", "title"),
                Arguments.of("issues", "content"), Arguments.of("tags", "name"),
                Arguments.of("posts", "issueId"), Arguments.of("posts", "content"));
    }

    private static Stream<Arguments> uniqueFields() {
        return Stream.of(Arguments.of("users", "login", 40301, 40901),
                Arguments.of("issues", "title", 40302, 40902), Arguments.of("tags", "name", 40903, 40903));
    }

    private static Stream<Arguments> foreignKeys() {
        return Stream.of(Arguments.of("issues", "userId", 40401), Arguments.of("posts", "issueId", 40402));
    }
}
