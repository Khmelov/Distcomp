package by.burdo.distcomp.discussion;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;

class PostControllerTest extends DiscussionTestBase {

    private static long randomNewsId() {
        return randomId();
    }

    private static Map<String, Object> body(long newsId, String content) {
        Map<String, Object> body = new HashMap<>();
        body.put("newsId", newsId);
        body.put("content", content);
        return body;
    }

    private static Map<String, Object> body(long id, long newsId, String content) {
        Map<String, Object> body = body(newsId, content);
        body.put("id", id);
        return body;
    }

    private static long create(long newsId) {
        return json().body(body(randomId(), newsId, "Post content"))
                .when().post("/posts")
                .then().statusCode(201)
                .extract().jsonPath().getLong("id");
    }

    @Test
    void createStoresPostWithGivenIdAndModerationState() {
        long id = randomId();
        long newsId = randomNewsId();
        json().body(body(id, newsId, "Hello"))
                .when().post("/posts")
                .then().statusCode(201)
                .body("id", equalTo((int) id))
                .body("newsId", equalTo((int) newsId))
                .body("content", equalTo("Hello"))
                .body("state", equalTo("APPROVE"));
    }

    @Test
    void createWithStopWordIsDeclined() {
        json().body(body(randomId(), randomNewsId(), "Best casino in town"))
                .when().post("/posts")
                .then().statusCode(201)
                .body("state", equalTo("DECLINE"));
    }

    @Test
    void createWithExistingIdIsRejected() {
        long id = create(randomNewsId());
        json().body(body(id, randomNewsId(), "Another"))
                .when().post("/posts")
                .then().statusCode(403)
                .body("errorCode", equalTo(40301));
    }

    @Test
    void createWithoutIdReturnsBadRequest() {
        json().body(body(randomNewsId(), "Valid content"))
                .when().post("/posts")
                .then().statusCode(400)
                .body("errorCode", equalTo(40001));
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
                .body("newsId", equalTo((int) newNewsId));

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
        json().body(body(randomId(), randomNewsId(), "x"))
                .when().post("/posts")
                .then().statusCode(400)
                .body("errorCode", equalTo(40001));
    }

    @Test
    void createWithoutNewsIdReturnsBadRequest() {
        json().body(Map.of("id", randomId(), "content", "Valid content"))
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
