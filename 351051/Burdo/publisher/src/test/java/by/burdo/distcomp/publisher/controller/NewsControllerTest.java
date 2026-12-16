package by.burdo.distcomp.publisher.controller;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;

class NewsControllerTest extends ApiTestBase {

    @Test
    void createReturnsNewsWithTimestamps() {
        long editorId = createEditor();
        String title = unique("title");

        json().body(newsBody(editorId, title))
                .when().post("/news")
                .then().statusCode(201)
                .body("id", notNullValue())
                .body("editorId", equalTo((int) editorId))
                .body("title", equalTo(title))
                .body("content", equalTo("News content"))
                .body("created", notNullValue())
                .body("modified", notNullValue());
    }

    @Test
    void findByIdAndFindAllReturnNews() {
        long newsId = createNews(createEditor());
        given().when().get("/news/{id}", newsId)
                .then().statusCode(200)
                .body("id", equalTo((int) newsId));
        given().when().get("/news")
                .then().statusCode(200)
                .body("id", hasItem((int) newsId));
    }

    @Test
    void updateChangesFieldsAndKeepsCreated() {
        long editorId = createEditor();
        long newsId = createNews(editorId);
        String created = given().get("/news/{id}", newsId).jsonPath().getString("created");
        String title = unique("updated");
        Map<String, Object> body = newsBody(editorId, title);
        body.put("id", newsId);

        json().body(body)
                .when().put("/news")
                .then().statusCode(200)
                .body("title", equalTo(title))
                .body("created", equalTo(created));
    }

    @Test
    void updateWithIdInPathReplacesStickers() {
        long editorId = createEditor();
        String oldSticker = unique("s");
        String newSticker = unique("s");
        long newsId = createNews(editorId, List.of(oldSticker));
        Map<String, Object> body = newsBody(editorId, unique("updated"));
        body.put("stickers", List.of(newSticker));

        json().body(body).when().put("/news/{id}", newsId).then().statusCode(200);

        given().when().get("/news/{id}/stickers", newsId)
                .then().statusCode(200)
                .body("name", containsInAnyOrder(newSticker));
    }

    @Test
    void deleteRemovesNewsAndItsPosts() {
        long newsId = createNews(createEditor());
        long postId = createPost(newsId);

        given().when().delete("/news/{id}", newsId).then().statusCode(204);

        given().when().get("/news/{id}", newsId)
                .then().statusCode(404)
                .body("errorCode", equalTo(40401));
        given().when().get("/posts/{id}", postId).then().statusCode(404);
    }

    @Test
    void deleteRemovesStickersThatAreNoLongerUsed() {
        String sharedName = unique("s");
        String exclusiveName = unique("s");
        long editorId = createEditor();
        long newsId = createNews(editorId, List.of(sharedName, exclusiveName));
        createNews(editorId, List.of(sharedName));

        given().when().delete("/news/{id}", newsId).then().statusCode(204);

        given().when().get("/stickers")
                .then().statusCode(200)
                .body("name", hasItem(sharedName))
                .body("name", not(hasItem(exclusiveName)));
    }

    @Test
    void findAllSupportsPaginationAndSorting() {
        long editorId = createEditor();
        createNews(editorId);
        createNews(editorId);
        long newest = createNews(editorId);

        List<Integer> ids = given().queryParam("page", 0).queryParam("size", 2).queryParam("sort", "id,desc")
                .when().get("/news")
                .then().statusCode(200)
                .body("$", hasSize(2))
                .extract().jsonPath().getList("id", Integer.class);

        assertThat(ids.get(0)).isEqualTo((int) newest);
        assertThat(ids.get(0)).isGreaterThan(ids.get(1));
    }

    @Test
    void findAllWithUnknownSortPropertyReturnsBadRequest() {
        given().queryParam("sort", "unknown")
                .when().get("/news")
                .then().statusCode(400)
                .body("errorCode", equalTo(40002));
    }

    @Test
    void createWithMissingEditorReturnsBadRequest() {
        json().body(newsBody(Long.MAX_VALUE, unique("title")))
                .when().post("/news")
                .then().statusCode(400)
                .body("errorCode", equalTo(40003));
    }

    @Test
    void createWithShortContentReturnsBadRequest() {
        Map<String, Object> body = newsBody(createEditor(), unique("title"));
        body.put("content", "abc");
        json().body(body)
                .when().post("/news")
                .then().statusCode(400)
                .body("errorCode", equalTo(40001));
    }

    @Test
    void createWithDuplicateTitleReturnsForbidden() {
        long editorId = createEditor();
        String title = unique("title");
        json().body(newsBody(editorId, title)).post("/news").then().statusCode(201);

        json().body(newsBody(editorId, title))
                .when().post("/news")
                .then().statusCode(403)
                .body("errorCode", equalTo(40301));
    }

    @Test
    void updateMissingNewsReturnsNotFound() {
        json().body(newsBody(createEditor(), unique("title")))
                .when().put("/news/{id}", Long.MAX_VALUE)
                .then().statusCode(404);
    }

    @Test
    void findEditorByNewsId() {
        long editorId = createEditor();
        long newsId = createNews(editorId);

        given().when().get("/news/{id}/editor", newsId)
                .then().statusCode(200)
                .body("id", equalTo((int) editorId));
    }

    @Test
    void findStickersByNewsId() {
        String first = unique("s");
        String second = unique("s");
        long newsId = createNews(createEditor(), List.of(first, second));

        given().when().get("/news/{id}/stickers", newsId)
                .then().statusCode(200)
                .body("name", containsInAnyOrder(first, second));
    }

    @Test
    void findPostsByNewsId() {
        long newsId = createNews(createEditor());
        long postId = createPost(newsId);

        given().when().get("/news/{id}/posts", newsId)
                .then().statusCode(200)
                .body("id", containsInAnyOrder((int) postId));
    }

    @Test
    void searchByStickerNameAndId() {
        String stickerName = unique("s");
        long tagged = createNews(createEditor(), List.of(stickerName));
        long untagged = createNews(createEditor());
        long stickerId = given().get("/news/{id}/stickers", tagged).jsonPath().getLong("[0].id");

        given().queryParam("stickerNames", stickerName)
                .when().get("/news")
                .then().statusCode(200)
                .body("id", containsInAnyOrder((int) tagged));
        given().queryParam("stickerIds", stickerId)
                .when().get("/news")
                .then().statusCode(200)
                .body("id", hasItem((int) tagged))
                .body("id", not(hasItem((int) untagged)));
    }

    @Test
    void searchByEditorLoginTitleAndContent() {
        String login = unique("login");
        long editorId = json().body(editorBody(login)).post("/editors").jsonPath().getLong("id");
        String title = unique("findme");
        long newsId = json().body(newsBody(editorId, title)).post("/news").jsonPath().getLong("id");

        given().queryParam("editorLogin", login)
                .queryParam("title", title.toUpperCase())
                .queryParam("content", "content")
                .when().get("/news")
                .then().statusCode(200)
                .body("id", containsInAnyOrder((int) newsId));
    }

    @Test
    void searchWithUnknownStickerOrLoginReturnsEmptyList() {
        given().queryParam("stickerNames", unique("missing"))
                .when().get("/news")
                .then().statusCode(200)
                .body("$", empty());
        given().queryParam("editorLogin", unique("missing"))
                .when().get("/news")
                .then().statusCode(200)
                .body("$", hasSize(0));
    }
}
