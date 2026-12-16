package by.bsuir.distcomp.publisher;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Проверка требований Task310: коды ответов, CRUD, валидация, обработка ошибок. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("inmemory")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class PublisherRestTest {

    private static final String API = "/api/v1.0";

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;

    private String body(Map<String, Object> map) throws Exception {
        return json.writeValueAsString(map);
    }

    @Test @Order(1)
    void createWriterReturns201() throws Exception {
        mvc.perform(post(API + "/writers").contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("login", "ivanov", "password", "password123",
                                             "firstname", "Иван", "lastname", "Иванов"))))
           .andExpect(status().isCreated())
           .andExpect(jsonPath("$.id").isNumber())
           .andExpect(jsonPath("$.login").value("ivanov"));
    }

    @Test @Order(2)
    void getWritersReturns200() throws Exception {
        mvc.perform(get(API + "/writers")).andExpect(status().isOk())
           .andExpect(jsonPath("$").isArray());
    }

    @Test @Order(3)
    void getWriterByIdReturns200() throws Exception {
        mvc.perform(get(API + "/writers/1")).andExpect(status().isOk())
           .andExpect(jsonPath("$.id").value(1));
    }

    @Test @Order(4)
    void updateWriterReturns200() throws Exception {
        mvc.perform(put(API + "/writers").contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("id", 1, "login", "ivanov2", "password", "password123",
                                             "firstname", "Иван", "lastname", "Петров"))))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$.lastname").value("Петров"));
    }

    @Test @Order(5)
    void patchWriterReturns200() throws Exception {
        mvc.perform(patch(API + "/writers/1").contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("firstname", "Пётр"))))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$.firstname").value("Пётр"));
    }

    @Test @Order(6)
    void invalidWriterReturns400() throws Exception {
        mvc.perform(post(API + "/writers").contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("login", "x", "password", "123",
                                             "firstname", "И", "lastname", "И"))))
           .andExpect(status().isBadRequest())
           .andExpect(jsonPath("$.errorCode").value(40001));
    }

    @Test @Order(7)
    void unknownWriterReturns404() throws Exception {
        mvc.perform(get(API + "/writers/999")).andExpect(status().isNotFound())
           .andExpect(jsonPath("$.errorCode").value(40401));
    }

    @Test @Order(8)
    void storyLifecycle() throws Exception {
        mvc.perform(post(API + "/stories").contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("writerId", 1, "title", "Первая история",
                                             "content", "Содержимое первой истории"))))
           .andExpect(status().isCreated())
           .andExpect(jsonPath("$.writerId").value(1));

        mvc.perform(post(API + "/tags").contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("name", "распределённые"))))
           .andExpect(status().isCreated());

        mvc.perform(post(API + "/notices").contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("storyId", 1, "content", "Комментарий к истории"))))
           .andExpect(status().isCreated())
           .andExpect(jsonPath("$.storyId").value(1));

        mvc.perform(get(API + "/stories")).andExpect(status().isOk());
        mvc.perform(get(API + "/tags")).andExpect(status().isOk());
        mvc.perform(get(API + "/notices")).andExpect(status().isOk());
    }

    @Test @Order(9)
    void filtersAndPagesCollections() throws Exception {
        for (String resource : java.util.List.of("writers", "stories", "tags", "notices")) {
            mvc.perform(get(API + "/" + resource).param("q", "unmatched-734"))
               .andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
        }
        mvc.perform(get(API + "/stories").param("q", "история").param("size", "1").param("sort", "DESC"))
           .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(1));
        mvc.perform(get(API + "/stories").param("size", "0")).andExpect(status().isBadRequest());
    }

    @Test @Order(9)
    void duplicateTagReturns403() throws Exception {
        mvc.perform(post(API + "/tags").contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("name", "дубликат"))))
           .andExpect(status().isCreated());
        mvc.perform(post(API + "/tags").contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("name", "дубликат"))))
           .andExpect(status().isForbidden())
           .andExpect(jsonPath("$.errorCode").value(40301));
    }

    @Test @Order(10)
    void sharedTagSurvivesUntilLastStoryIsDeleted() throws Exception {
        for (String title : java.util.List.of("alpha", "beta")) {
            mvc.perform(post(API + "/stories").contentType(MediaType.APPLICATION_JSON)
                    .content(body(Map.of("writerId", 1, "title", title, "content", "text",
                                         "tags", java.util.List.of("shared")))))
               .andExpect(status().isCreated());
        }
        mvc.perform(delete(API + "/stories/2")).andExpect(status().isNoContent());
        mvc.perform(get(API + "/tags")).andExpect(jsonPath("$[?(@.name == 'shared')]").isNotEmpty());
        mvc.perform(delete(API + "/stories/3")).andExpect(status().isNoContent());
        mvc.perform(get(API + "/tags")).andExpect(jsonPath("$[?(@.name == 'shared')]").isEmpty());
    }

    @Test @Order(11)
    void deleteReturns204() throws Exception {
        mvc.perform(delete(API + "/notices/1")).andExpect(status().isNoContent());
        mvc.perform(delete(API + "/stories/1")).andExpect(status().isNoContent());
        mvc.perform(delete(API + "/writers/1")).andExpect(status().isNoContent());
        mvc.perform(delete(API + "/writers/1")).andExpect(status().isNotFound());
    }
}
