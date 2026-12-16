package by.burdo.distcomp.publisher.controller;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.notNullValue;

class PostControllerTest extends ApiTestBase {

    @Test
    void createReturnsPost() {
        long newsId = createNews(createEditor());
        json().body(postBody(newsId))
                .when().post("/posts")
                .then().statusCode(201)
                .body("id", notNullValue())
                .body("newsId", equalTo((int) newsId))
                .body("content", equalTo("Post content"))
                .body("state", equalTo("APPROVE"));
    }

    @Test
    void findByIdAndFindAllReturnPost() {
        long id = createPost(createNews(createEditor()));
        given().when().get("/posts/{id}", id)
                .then().statusCode(200)
                .body("id", equalTo((int) id));
        given().when().get("/posts")
                .then().statusCode(200)
                .body("id", hasItem((int) id));
    }

    @Test
    void updateChangesContent() {
        long newsId = createNews(createEditor());
        long id = createPost(newsId);
        Map<String, Object> body = postBody(newsId);
        body.put("id", id);
        body.put("content", "Changed content");

        json().body(body)
                .when().put("/posts")
                .then().statusCode(200)
                .body("content", equalTo("Changed content"));
        json().body(postBody(newsId))
                .when().put("/posts/{id}", id)
                .then().statusCode(200)
                .body("content", equalTo("Post content"));
    }

    @Test
    void deleteRemovesPost() {
        long id = createPost(createNews(createEditor()));
        given().when().delete("/posts/{id}", id).then().statusCode(204);
        given().when().get("/posts/{id}", id)
                .then().statusCode(404)
                .body("errorCode", equalTo(40401));
    }

    @Test
    void createWithMissingNewsReturnsBadRequest() {
        json().body(postBody(Long.MAX_VALUE))
                .when().post("/posts")
                .then().statusCode(400)
                .body("errorCode", equalTo(40003));
    }

    @Test
    void createWithShortContentReturnsBadRequest() {
        Map<String, Object> body = postBody(createNews(createEditor()));
        body.put("content", "x");
        json().body(body)
                .when().post("/posts")
                .then().statusCode(400)
                .body("errorCode", equalTo(40001));
    }

    @Test
    void missingPostReturnsNotFound() {
        json().body(postBody(createNews(createEditor())))
                .when().put("/posts/{id}", Long.MAX_VALUE)
                .then().statusCode(404);
        given().when().delete("/posts/{id}", Long.MAX_VALUE)
                .then().statusCode(404);
    }
}
