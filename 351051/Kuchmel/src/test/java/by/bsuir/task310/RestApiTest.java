package by.bsuir.task310;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestConfig.class)
class RestApiTest {
    private static final String API = "/api/v1.0/";
    private static final long MISSING_ID = Long.MAX_VALUE;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private JdbcTemplate jdbc;

    @ParameterizedTest
    @ValueSource(strings = {"users", "issues", "tags", "posts"})
    void crud(String resource) throws Exception {
        String path = API + resource;
        ObjectNode body = validBody(resource);
        body.put("id", MISSING_ID);
        if (resource.equals("issues")) {
            body.put("created", "2000-01-01T00:00:00Z").put("modified", "2000-01-01T00:00:00Z");
        }
        JsonNode created = read(send(post(path + "/"), body).andExpect(status().isCreated()));
        long id = created.path("id").asLong();
        assertThat(id).isPositive().isNotEqualTo(MISSING_ID);
        body.put("id", id);

        Instant createdAt = null;
        if (resource.equals("issues")) {
            createdAt = Instant.parse(created.path("created").asText());
            assertThat(createdAt).isAfter(Instant.parse("2000-01-01T00:00:00Z"));
            assertThat(Instant.parse(created.path("modified").asText())).isEqualTo(createdAt);
            body.set("created", created.get("created"));
            body.set("modified", created.get("modified"));
        }
        assertThat(created).isEqualTo(json.readTree(json.writeValueAsBytes(body)));
        assertThat(read(mvc.perform(get(path + "/{id}", id)).andExpect(status().isOk()))).isEqualTo(created);

        JsonNode collection = read(mvc.perform(get(path + "/")).andExpect(status().isOk()));
        assertThat(collection.isArray()).isTrue();
        assertThat(collection).contains(created);

        switch (resource) {
            case "users" -> body.put("firstname", "Updated");
            case "tags" -> body.put("name", "edited-" + token());
            case "issues", "posts" -> body.put("content", "Updated content");
            default -> throw new IllegalArgumentException(resource);
        }
        JsonNode updated = read(send(put(path + "/"), body).andExpect(status().isOk()));
        if (resource.equals("issues")) {
            assertThat(Instant.parse(updated.path("created").asText())).isEqualTo(createdAt);
            assertThat(Instant.parse(updated.path("modified").asText())).isAfter(createdAt);
            body.set("modified", updated.get("modified"));
        }
        assertThat(updated).isEqualTo(json.readTree(json.writeValueAsBytes(body)));
        assertThat(read(mvc.perform(get(path + "/{id}", id)).andExpect(status().isOk()))).isEqualTo(updated);

        mvc.perform(delete(path + "/{id}", id)).andExpect(status().isNoContent())
                .andExpect(content().string(""));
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
