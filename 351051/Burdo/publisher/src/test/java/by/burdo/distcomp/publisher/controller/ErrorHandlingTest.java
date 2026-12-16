package by.burdo.distcomp.publisher.controller;

import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

class ErrorHandlingTest extends ApiTestBase {

    @Test
    void malformedJsonReturnsBadRequest() {
        json().body("{ not json")
                .when().post("/editors")
                .then().statusCode(400)
                .body("errorCode", equalTo(40002))
                .body("errorMessage", notNullValue());
    }

    @Test
    void nonNumericIdReturnsBadRequest() {
        given().when().get("/editors/abc")
                .then().statusCode(400)
                .body("errorCode", equalTo(40002));
    }

    @Test
    void invalidSearchParameterReturnsBadRequest() {
        given().queryParam("stickerIds", "abc")
                .when().get("/news")
                .then().statusCode(400)
                .body("errorCode", equalTo(40002));
    }

    @Test
    void unknownResourceReturnsNotFound() {
        given().when().get("/unknown")
                .then().statusCode(404)
                .body("errorCode", equalTo(40402));
    }

    @Test
    void unsupportedMethodReturnsMethodNotAllowed() {
        given().when().patch("/editors")
                .then().statusCode(405)
                .body("errorCode", equalTo(40501));
    }
}
