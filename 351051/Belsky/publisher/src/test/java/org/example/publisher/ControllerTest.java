package org.example.publisher;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Test
    void seedEditorExists() throws Exception {
        mvc.perform(get("/api/v1.0/editors/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.login").value("romnsrg@gmail.com"))
                .andExpect(jsonPath("$.firstname").value("Роман"))
                .andExpect(jsonPath("$.lastname").value("Бельский"));
    }

    @Test
    void editorCrudAndErrors() throws Exception {
        String createBody = json.writeValueAsString(Map.of(
                "login", "user1@test.by",
                "password", "secret123",
                "firstname", "Ivan",
                "lastname", "Petrov"
        ));

        long id = postAndGetId("/api/v1.0/editors", createBody);

        mvc.perform(post("/api/v1.0/editors").contentType(MediaType.APPLICATION_JSON).content(createBody))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value(40301));

        mvc.perform(post("/api/v1.0/editors").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of(
                        "login", "a",
                        "password", "123",
                        "firstname", "I",
                        "lastname", "P"
                ))))
                .andExpect(status().isBadRequest());

        mvc.perform(get("/api/v1.0/editors/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.login").value("user1@test.by"));

        String updateBody = json.writeValueAsString(Map.of(
                "id", id,
                "login", "user1_upd@test.by",
                "password", "secret456",
                "firstname", "Petr",
                "lastname", "Ivanov"
        ));

        mvc.perform(put("/api/v1.0/editors").contentType(MediaType.APPLICATION_JSON).content(updateBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.login").value("user1_upd@test.by"));

        mvc.perform(delete("/api/v1.0/editors/" + id))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/v1.0/editors/" + id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value(40401));
    }

    @Test
    void labelCrudAndErrors() throws Exception {
        String createBody = json.writeValueAsString(Map.of("name", "backend"));
        long id = postAndGetId("/api/v1.0/labels", createBody);

        mvc.perform(post("/api/v1.0/labels").contentType(MediaType.APPLICATION_JSON).content(createBody))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value(40303));

        mvc.perform(post("/api/v1.0/labels").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("name", "x"))))
                .andExpect(status().isBadRequest());

        mvc.perform(get("/api/v1.0/labels"))
                .andExpect(status().isOk());

        mvc.perform(put("/api/v1.0/labels/" + id).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("name", "java"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("java"));

        mvc.perform(delete("/api/v1.0/labels/" + id))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/v1.0/labels/" + id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value(40403));
    }

    @Test
    void issueAndMessageCrud() throws Exception {
        String issueCreate = json.writeValueAsString(Map.of(
                "editorId", 1,
                "title", "First issue",
                "content", "Issue text content"
        ));

        long issueId = postAndGetId("/api/v1.0/issues", issueCreate);

        mvc.perform(post("/api/v1.0/issues").contentType(MediaType.APPLICATION_JSON).content(issueCreate))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value(40302));

        mvc.perform(post("/api/v1.0/issues").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of(
                        "editorId", 9999,
                        "title", "Missing editor",
                        "content", "Valid text"
                ))))
                .andExpect(status().isNotFound());

        mvc.perform(get("/api/v1.0/issues/" + issueId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.created").exists())
                .andExpect(jsonPath("$.modified").exists());

        mvc.perform(put("/api/v1.0/issues/" + issueId).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of(
                        "editorId", 1,
                        "title", "Updated issue",
                        "content", "Updated content text"
                ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Updated issue"));

        String msgCreate = json.writeValueAsString(Map.of(
                "issueId", issueId,
                "content", "Hello message"
        ));
        long msgId = postAndGetId("/api/v1.0/messages", msgCreate);

        mvc.perform(post("/api/v1.0/messages").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of(
                        "issueId", 9999,
                        "content", "No issue"
                ))))
                .andExpect(status().isNotFound());

        mvc.perform(get("/api/v1.0/messages/" + msgId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("Hello message"));

        mvc.perform(put("/api/v1.0/messages").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of(
                        "id", msgId,
                        "issueId", issueId,
                        "content", "Changed message"
                ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("Changed message"));

        mvc.perform(delete("/api/v1.0/messages/" + msgId))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/v1.0/messages/" + msgId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value(40404));

        mvc.perform(delete("/api/v1.0/issues/" + issueId))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/v1.0/issues/" + issueId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value(40402));
    }

    private long postAndGetId(String url, String body) throws Exception {
        MvcResult result = mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode node = json.readTree(result.getResponse().getContentAsString());
        return node.get("id").asLong();
    }
}
