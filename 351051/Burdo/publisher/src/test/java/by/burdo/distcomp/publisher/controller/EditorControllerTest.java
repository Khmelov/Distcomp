package by.burdo.distcomp.publisher.controller;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.equalTo;

class EditorControllerTest extends ApiTestBase {

    @Test
    void defaultEditorIsCreatedOnStartup() {
        given().when().get("/editors")
                .then().statusCode(200)
                .body("find { it.login == 'masha.burdo@gmail.com' }.firstname", equalTo("Мария"))
                .body("find { it.login == 'masha.burdo@gmail.com' }.lastname", equalTo("Бурдо"));
    }

    @Test
    void createReturnsCreatedEditor() {
        String login = unique("login");
        json().body(editorBody(login))
                .when().post("/editors")
                .then().statusCode(201)
                .body("id", notNullValue())
                .body("login", equalTo(login))
                .body("password", equalTo("password123"))
                .body("firstname", equalTo("Firstname"))
                .body("lastname", equalTo("Lastname"));
    }

    @Test
    void findByIdAndFindAllReturnEditor() {
        long id = createEditor();
        given().when().get("/editors/{id}", id)
                .then().statusCode(200)
                .body("id", equalTo((int) id));
        given().when().get("/editors")
                .then().statusCode(200)
                .body("id", hasItem((int) id));
    }

    @Test
    void updateWithIdInBodyChangesEditor() {
        long id = createEditor();
        String login = unique("updated");
        Map<String, Object> body = editorBody(login);
        body.put("id", id);
        body.put("firstname", "Changed");

        json().body(body)
                .when().put("/editors")
                .then().statusCode(200)
                .body("id", equalTo((int) id))
                .body("login", equalTo(login))
                .body("firstname", equalTo("Changed"));
    }

    @Test
    void updateWithIdInPathChangesEditor() {
        long id = createEditor();
        String login = unique("updated");

        json().body(editorBody(login))
                .when().put("/editors/{id}", id)
                .then().statusCode(200)
                .body("id", equalTo((int) id))
                .body("login", equalTo(login));
    }

    @Test
    void updateKeepingOwnLoginSucceeds() {
        String login = unique("login");
        long id = json().body(editorBody(login)).post("/editors").jsonPath().getLong("id");

        json().body(editorBody(login))
                .when().put("/editors/{id}", id)
                .then().statusCode(200);
    }

    @Test
    void deleteRemovesEditor() {
        long id = createEditor();
        given().when().delete("/editors/{id}", id)
                .then().statusCode(204);
        given().when().get("/editors/{id}", id)
                .then().statusCode(404)
                .body("errorCode", equalTo(40401))
                .body("errorMessage", equalTo("Editor with id " + id + " not found"));
    }

    @Test
    void deleteRemovesNewsAndPostsOfEditor() {
        long editorId = createEditor();
        long newsId = createNews(editorId);
        long postId = createPost(newsId);

        given().when().delete("/editors/{id}", editorId).then().statusCode(204);

        given().when().get("/news/{id}", newsId).then().statusCode(404);
        given().when().get("/posts/{id}", postId).then().statusCode(404);
    }

    @Test
    void createWithTooShortLoginReturnsBadRequest() {
        json().body(editorBody("a"))
                .when().post("/editors")
                .then().statusCode(400)
                .body("errorCode", equalTo(40001));
    }

    @Test
    void createWithTooShortPasswordReturnsBadRequest() {
        Map<String, Object> body = editorBody(unique("login"));
        body.put("password", "short");
        json().body(body)
                .when().post("/editors")
                .then().statusCode(400)
                .body("errorCode", equalTo(40001));
    }

    @Test
    void createWithMissingFieldsReturnsBadRequest() {
        json().body(Map.of("login", unique("login")))
                .when().post("/editors")
                .then().statusCode(400)
                .body("errorCode", equalTo(40001));
    }

    @Test
    void createWithDuplicateLoginReturnsForbidden() {
        String login = unique("login");
        json().body(editorBody(login)).post("/editors").then().statusCode(201);

        json().body(editorBody(login))
                .when().post("/editors")
                .then().statusCode(403)
                .body("errorCode", equalTo(40301));
    }

    @Test
    void updateWithoutIdReturnsBadRequest() {
        json().body(editorBody(unique("login")))
                .when().put("/editors")
                .then().statusCode(400)
                .body("errorCode", equalTo(40001));
    }

    @Test
    void updateMissingEditorReturnsNotFound() {
        json().body(editorBody(unique("login")))
                .when().put("/editors/{id}", Long.MAX_VALUE)
                .then().statusCode(404)
                .body("errorCode", equalTo(40401));
    }

    @Test
    void deleteMissingEditorReturnsNotFound() {
        given().when().delete("/editors/{id}", Long.MAX_VALUE)
                .then().statusCode(404)
                .body("errorCode", equalTo(40401));
    }
}
