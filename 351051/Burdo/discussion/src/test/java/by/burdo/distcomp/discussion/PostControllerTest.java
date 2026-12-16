package by.burdo.distcomp.discussion;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;

class PostControllerTest extends DiscussionTestBase {

    private static long randomNewsId() {
        return ThreadLocalRandom.current().nextLong(1_000_000, Long.MAX_VALUE);
    }

    private static Map<String, Object> body(long newsId, String content) {
        Map<String, Object> body = new HashMap<>();
        body.put("newsId", newsId);
        body.put("content", content);
        return body;
    }

    private static long create(long newsId) {
        return json().body(body(newsId, "Post content"))
                .when().post("/posts")
                .then().statusCode(201)
                .extract().jsonPath().getLong("id");
    }

    @Test
    void createReturnsPostWithGeneratedId() {
        long newsId = randomNewsId();
        json().body(body(newsId, "Hello"))
                .when().post("/posts")
                .then().statusCode(201)
                .body("id", notNullValue())
                .body("newsId", equalTo(newsId))
                .body("content", equalTo("Hello"));
    }

    @Test
    void findByIdAndFindAllReturnPost() {
        long id = create(randomNewsId());
        given().when().get("/posts/{id}", id)
                .then().statusCode(200)
                .body("id", equalTo((int) id));
        given().when().get("/posts")
                .then().statusCode(200)
                .body("id", hasItem((int) id));
    }

    @Test
    void findByNewsIdReturnsOnlyPostsOfThatNews() {
        long newsId = randomNewsId();
        long first = create(newsId);
        long second = create(newsId);
        create(randomNewsId());

        given().queryParam("newsId", newsId)
                .when().get("/posts")
                .then().statusCode(200)
                .body("id", containsInAnyOrder((int) first, (int) second));
    }

    @Test
    void updateWithIdInBodyChangesContent() {
        long newsId = randomNewsId();
        long id = create(newsId);
        Map<String, Object> body = body(newsId, "Changed");
        body.put("id", id);

        json().body(body)
                .when().put("/posts")
                .then().statusCode(200)
                .body("content", equalTo("Changed"));
        given().when().get("/posts/{id}", id)
                .then().body("content", equalTo("Changed"));
    }

    @Test
    void updateMovingPostToAnotherNewsUpdatesBothLookups() {
        long oldNewsId = randomNewsId();
        long newNewsId = randomNewsId();
        long id = create(oldNewsId);

        json().body(body(newNewsId, "Moved"))
                .when().put("/posts/{id}", id)
                .then().statusCode(200)
                .body("newsId", equalTo(newNewsId));

        given().queryParam("newsId", oldNewsId).when().get("/posts")
                .then().body("$", empty());
        given().queryParam("newsId", newNewsId).when().get("/posts")
                .then().body("id", containsInAnyOrder((int) id));
    }

    @Test
    void deleteRemovesPost() {
        long newsId = randomNewsId();
        long id = create(newsId);

        given().when().delete("/posts/{id}", id).then().statusCode(204);

        given().when().get("/posts/{id}", id)
                .then().statusCode(404)
                .body("errorCode", equalTo(40401))
                .body("errorMessage", equalTo("Post with id " + id + " not found"));
        given().queryParam("newsId", newsId).when().get("/posts")
                .then().body("$", empty());
    }

    @Test
    void deleteByNewsIdRemovesAllPostsOfNews() {
        long newsId = randomNewsId();
        long first = create(newsId);
        long other = create(randomNewsId());
        create(newsId);

        given().queryParam("newsId", newsId).when().delete("/posts").then().statusCode(204);

        given().when().get("/posts/{id}", first).then().statusCode(404);
        given().when().get("/posts")
                .then().body("id", hasItem((int) other))
                .body("id", not(hasItem((int) first)));
    }

    @Test
    void deleteByNewsIdWithoutPostsSucceeds() {
        given().queryParam("newsId", randomNewsId()).when().delete("/posts").then().statusCode(204);
    }

    @Test
    void createWithShortContentReturnsBadRequest() {
        json().body(body(randomNewsId(), "x"))
                .when().post("/posts")
                .then().statusCode(400)
                .body("errorCode", equalTo(40001));
    }

    @Test
    void createWithoutNewsIdReturnsBadRequest() {
        json().body(Map.of("content", "Valid content"))
                .when().post("/posts")
                .then().statusCode(400)
                .body("errorCode", equalTo(40001));
    }

    @Test
    void updateWithoutIdReturnsBadRequest() {
        json().body(body(randomNewsId(), "Valid content"))
                .when().put("/posts")
                .then().statusCode(400)
                .body("errorCode", equalTo(40001));
    }

    @Test
    void missingPostReturnsNotFound() {
        json().body(body(randomNewsId(), "Valid content"))
                .when().put("/posts/{id}", Long.MAX_VALUE)
                .then().statusCode(404);
        given().when().delete("/posts/{id}", Long.MAX_VALUE)
                .then().statusCode(404);
    }

    @Test
    void malformedRequestsReturnBadRequest() {
        json().body("{ not json").when().post("/posts")
                .then().statusCode(400).body("errorCode", equalTo(40002));
        given().when().get("/posts/abc")
                .then().statusCode(400).body("errorCode", equalTo(40002));
    }

    @Test
    void unknownPathAndUnsupportedMethodAreReported() {
        given().when().get("/unknown")
                .then().statusCode(404).body("errorCode", equalTo(40402));
        given().when().patch("/posts")
                .then().statusCode(405).body("errorCode", equalTo(40501));
    }
}
