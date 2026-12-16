package by.burdo.distcomp.publisher.cache;

import by.burdo.distcomp.publisher.client.InMemoryDiscussionClient;
import by.burdo.distcomp.publisher.controller.ApiTestBase;
import by.burdo.distcomp.publisher.dto.response.PostResponseTo;
import by.burdo.distcomp.publisher.dto.response.PostState;
import by.burdo.distcomp.publisher.model.Editor;
import by.burdo.distcomp.publisher.repository.EditorRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;

class CachingTest extends ApiTestBase {

    @Autowired
    private EditorRepository editorRepository;

    @Autowired
    private InMemoryDiscussionClient discussionClient;

    @Autowired
    private StringRedisTemplate redis;

    @AfterEach
    void restoreModeration() {
        discussionClient.setModerationResult(PostState.APPROVE);
    }

    @Test
    void createdEditorIsStoredInRedisAsJson() {
        long id = createEditor();

        String cached = redis.opsForValue().get("distcomp:editors:" + id);

        assertThat(cached).contains("\"id\":" + id).contains("\"login\"");
        assertThat(redis.getExpire("distcomp:editors:" + id)).isPositive();
    }

    @Test
    void editorIsReadFromCacheUntilChangedThroughApi() {
        long id = createEditor();
        String cachedLogin = given().get("/editors/{id}", id).then().extract().path("login");
        Editor editor = editorRepository.findById(id).orElseThrow();
        editor.setLogin(unique("direct"));
        editorRepository.save(editor);

        given().get("/editors/{id}", id).then().statusCode(200).body("login", equalTo(cachedLogin));

        String newLogin = unique("api");
        json().body(editorBody(newLogin)).put("/editors/{id}", id).then().statusCode(200);
        given().get("/editors/{id}", id).then().statusCode(200).body("login", equalTo(newLogin));
    }

    @Test
    void deletedEditorIsEvicted() {
        long id = createEditor();
        given().get("/editors/{id}", id).then().statusCode(200);

        given().delete("/editors/{id}", id).then().statusCode(204);

        given().get("/editors/{id}", id).then().statusCode(404);
        assertThat(redis.hasKey("distcomp:editors:" + id)).isFalse();
    }

    @Test
    void postIsReadFromCacheAfterDirectWriteToDiscussion() {
        long newsId = createNews(createEditor());
        long id = createPost(newsId);
        discussionClient.overwrite(new PostResponseTo(id, newsId, "Direct write", PostState.APPROVE));

        given().get("/posts/{id}", id).then().statusCode(200).body("content", equalTo("Post content"));

        Map<String, Object> body = postBody(newsId);
        body.put("content", "Through publisher");
        json().body(body).put("/posts/{id}", id).then().statusCode(200);
        given().get("/posts/{id}", id).then().body("content", equalTo("Through publisher"));
    }

    @Test
    void pendingPostIsNotCached() {
        long newsId = createNews(createEditor());
        discussionClient.setModerationResult(PostState.PENDING);
        long id = createPost(newsId);
        given().get("/posts/{id}", id).then().body("state", equalTo("PENDING"));

        discussionClient.overwrite(new PostResponseTo(id, newsId, "Post content", PostState.APPROVE));

        given().get("/posts/{id}", id).then().body("state", equalTo("APPROVE"));
    }

    @Test
    void deletingNewsEvictsNewsItsPostsAndUnusedStickers() {
        long newsId = createNews(createEditor(), List.of(unique("tag")));
        long stickerId = stickerIdOf(newsId);
        long postId = createPost(newsId);
        given().get("/news/{id}", newsId).then().statusCode(200);
        given().get("/stickers/{id}", stickerId).then().statusCode(200);
        given().get("/posts/{id}", postId).then().statusCode(200);

        given().delete("/news/{id}", newsId).then().statusCode(204);

        given().get("/news/{id}", newsId).then().statusCode(404);
        given().get("/stickers/{id}", stickerId).then().statusCode(404);
        given().get("/posts/{id}", postId).then().statusCode(404);
    }

    @Test
    void deletingEditorEvictsTheirNews() {
        long editorId = createEditor();
        long newsId = createNews(editorId);
        given().get("/news/{id}", newsId).then().statusCode(200);

        given().delete("/editors/{id}", editorId).then().statusCode(204);

        given().get("/news/{id}", newsId).then().statusCode(404);
    }

    @Test
    void stickerDroppedFromNewsIsEvicted() {
        long editorId = createEditor();
        String title = unique("title");
        Map<String, Object> body = newsBody(editorId, title);
        body.put("stickers", List.of(unique("old")));
        long newsId = json().body(body).post("/news").then().statusCode(201).extract().jsonPath().getLong("id");
        long oldStickerId = stickerIdOf(newsId);
        given().get("/stickers/{id}", oldStickerId).then().statusCode(200);

        body.put("stickers", List.of(unique("new")));
        json().body(body).put("/news/{id}", newsId).then().statusCode(200);

        given().get("/stickers/{id}", oldStickerId).then().statusCode(404);
    }

    private static long stickerIdOf(long newsId) {
        return given().get("/news/{id}/stickers", newsId).then().statusCode(200)
                .extract().jsonPath().getLong("[0].id");
    }
}
