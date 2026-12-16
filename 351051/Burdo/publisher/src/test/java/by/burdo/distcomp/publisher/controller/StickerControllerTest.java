package by.burdo.distcomp.publisher.controller;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.notNullValue;

class StickerControllerTest extends ApiTestBase {

    @Test
    void createReturnsSticker() {
        String name = unique("s");
        json().body(Map.of("name", name))
                .when().post("/stickers")
                .then().statusCode(201)
                .body("id", notNullValue())
                .body("name", equalTo(name));
    }

    @Test
    void findByIdAndFindAllReturnSticker() {
        long id = createSticker(unique("s"));
        given().when().get("/stickers/{id}", id)
                .then().statusCode(200)
                .body("id", equalTo((int) id));
        given().when().get("/stickers")
                .then().statusCode(200)
                .body("id", hasItem((int) id));
    }

    @Test
    void updateChangesName() {
        long id = createSticker(unique("s"));
        String name = unique("u");

        json().body(Map.of("id", id, "name", name))
                .when().put("/stickers")
                .then().statusCode(200)
                .body("name", equalTo(name));
        json().body(Map.of("name", name))
                .when().put("/stickers/{id}", id)
                .then().statusCode(200);
    }

    @Test
    void deleteRemovesStickerFromNews() {
        String name = unique("s");
        long newsId = createNews(createEditor(), List.of(name));
        long stickerId = given().get("/news/{id}/stickers", newsId).jsonPath().getLong("[0].id");

        given().when().delete("/stickers/{id}", stickerId).then().statusCode(204);

        given().when().get("/stickers/{id}", stickerId).then().statusCode(404);
        given().when().get("/news/{id}/stickers", newsId)
                .then().statusCode(200)
                .body("$", empty());
    }

    @Test
    void createWithTooLongNameReturnsBadRequest() {
        json().body(Map.of("name", "x".repeat(33)))
                .when().post("/stickers")
                .then().statusCode(400)
                .body("errorCode", equalTo(40001));
    }

    @Test
    void createWithDuplicateNameReturnsForbidden() {
        String name = unique("s");
        createSticker(name);

        json().body(Map.of("name", name))
                .when().post("/stickers")
                .then().statusCode(403)
                .body("errorCode", equalTo(40301));
    }

    @Test
    void missingStickerReturnsNotFound() {
        given().when().get("/stickers/{id}", Long.MAX_VALUE)
                .then().statusCode(404)
                .body("errorCode", equalTo(40401));
        given().when().delete("/stickers/{id}", Long.MAX_VALUE)
                .then().statusCode(404);
    }
}
