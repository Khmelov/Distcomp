package by.burdo.distcomp.publisher.controller;

import by.burdo.distcomp.publisher.client.DiscussionClientTestConfig;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.testcontainers.containers.PostgreSQLContainer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(DiscussionClientTestConfig.class)
abstract class ApiTestBase {

    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    static {
        POSTGRES.start();
    }

    @LocalServerPort
    private int port;

    @BeforeEach
    void configureRestAssured() {
        RestAssured.port = port;
        RestAssured.basePath = ApiPaths.V1;
    }

    protected static RequestSpecification json() {
        return given().contentType(ContentType.JSON);
    }

    protected static String unique(String prefix) {
        return prefix + UUID.randomUUID().toString().substring(0, 8);
    }

    protected static Map<String, Object> editorBody(String login) {
        Map<String, Object> body = new HashMap<>();
        body.put("login", login);
        body.put("password", "password123");
        body.put("firstname", "Firstname");
        body.put("lastname", "Lastname");
        return body;
    }

    protected static Map<String, Object> newsBody(long editorId, String title) {
        Map<String, Object> body = new HashMap<>();
        body.put("editorId", editorId);
        body.put("title", title);
        body.put("content", "News content");
        return body;
    }

    protected static Map<String, Object> postBody(long newsId) {
        Map<String, Object> body = new HashMap<>();
        body.put("newsId", newsId);
        body.put("content", "Post content");
        return body;
    }

    protected long createEditor() {
        return createAndGetId("/editors", editorBody(unique("login")));
    }

    protected long createNews(long editorId) {
        return createAndGetId("/news", newsBody(editorId, unique("title")));
    }

    protected long createNews(long editorId, List<String> stickers) {
        Map<String, Object> body = newsBody(editorId, unique("title"));
        body.put("stickers", stickers);
        return createAndGetId("/news", body);
    }

    protected long createSticker(String name) {
        return createAndGetId("/stickers", Map.of("name", name));
    }

    protected long createPost(long newsId) {
        return createAndGetId("/posts", postBody(newsId));
    }

    private static long createAndGetId(String path, Map<String, Object> body) {
        return json().body(body)
                .when().post(path)
                .then().statusCode(201)
                .extract().jsonPath().getLong("id");
    }
}
