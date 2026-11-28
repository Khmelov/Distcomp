package com.example.discussion;

import com.example.discussion.repository.ReactionRepository;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ReactionApiTests {

    @LocalServerPort
    private int port;

    @Autowired
    private ReactionRepository repository;

    @BeforeEach
    void setUp() {
        RestAssured.port = port;
        RestAssured.basePath = "/api/v1.0";
        repository.deleteAll();
    }

    @Test
    void createAndGetReaction() {
        String id = given().contentType(ContentType.JSON)
                .body("{\"tweetId\": 1, \"content\": \"Test reaction content\"}")
                .when().post("/reactions")
                .then().statusCode(201)
                .body("tweetId", equalTo(1))
                .body("content", equalTo("Test reaction content"))
                .body("id", notNullValue())
                .extract().path("id");

        given().pathParam("tweetId", 1).pathParam("id", id)
                .when().get("/reactions/{tweetId}/{id}")
                .then().statusCode(200)
                .body("id", equalTo(id))
                .body("content", equalTo("Test reaction content"));
    }

    @Test
    void getAllReactions() {
        given().contentType(ContentType.JSON)
                .body("{\"tweetId\": 10, \"content\": \"first reaction\"}")
                .when().post("/reactions").then().statusCode(201);
        given().contentType(ContentType.JSON)
                .body("{\"tweetId\": 10, \"content\": \"second reaction\"}")
                .when().post("/reactions").then().statusCode(201);

        given().when().get("/reactions")
                .then().statusCode(200)
                .body("size()", equalTo(2));
    }

    @Test
    void getByTweetId() {
        given().contentType(ContentType.JSON)
                .body("{\"tweetId\": 2, \"content\": \"Reaction for tweet 2\"}")
                .when().post("/reactions").then().statusCode(201);

        given().pathParam("tweetId", 2)
                .when().get("/reactions/by-tweet/{tweetId}")
                .then().statusCode(200)
                .body("size()", greaterThan(0))
                .body("[0].tweetId", equalTo(2));
    }

    @Test
    void updateReaction() {
        String id = given().contentType(ContentType.JSON)
                .body("{\"tweetId\": 3, \"content\": \"Original text\"}")
                .when().post("/reactions").then().statusCode(201).extract().path("id");

        given().contentType(ContentType.JSON)
                .pathParam("tweetId", 3).pathParam("id", id)
                .body("{\"tweetId\": 3, \"content\": \"Updated text\"}")
                .when().put("/reactions/{tweetId}/{id}")
                .then().statusCode(200)
                .body("content", equalTo("Updated text"));
    }

    @Test
    void deleteReaction() {
        String id = given().contentType(ContentType.JSON)
                .body("{\"tweetId\": 4, \"content\": \"To be deleted\"}")
                .when().post("/reactions").then().statusCode(201).extract().path("id");

        given().pathParam("tweetId", 4).pathParam("id", id)
                .when().delete("/reactions/{tweetId}/{id}")
                .then().statusCode(204);

        given().pathParam("tweetId", 4).pathParam("id", id)
                .when().get("/reactions/{tweetId}/{id}")
                .then().statusCode(404)
                .body("errorCode", equalTo(40404));
    }

    @Test
    void deleteByTweetId() {
        given().contentType(ContentType.JSON)
                .body("{\"tweetId\": 5, \"content\": \"first reaction\"}")
                .when().post("/reactions").then().statusCode(201);
        given().contentType(ContentType.JSON)
                .body("{\"tweetId\": 5, \"content\": \"second reaction\"}")
                .when().post("/reactions").then().statusCode(201);

        given().pathParam("tweetId", 5)
                .when().delete("/reactions/by-tweet/{tweetId}")
                .then().statusCode(204);

        given().pathParam("tweetId", 5)
                .when().get("/reactions/by-tweet/{tweetId}")
                .then().statusCode(200)
                .body("size()", equalTo(0));
    }

    @Test
    void validationError() {
        given().contentType(ContentType.JSON)
                .body("{\"tweetId\": null, \"content\": \"x\"}")
                .when().post("/reactions")
                .then().statusCode(400)
                .body("errorCode", equalTo(40001));
    }
}