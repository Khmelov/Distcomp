package org.example.discussion;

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
class MessageControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Test
    void messageCrudAndErrors() throws Exception {
        String createBody = json.writeValueAsString(Map.of(
                "issueId", 1,
                "content", "Hello message"
        ));

        MvcResult result = mvc.perform(post("/api/v1.0/messages").contentType(MediaType.APPLICATION_JSON).content(createBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.state").value("APPROVE"))
                .andReturn();
        JsonNode node = json.readTree(result.getResponse().getContentAsString());
        long id = node.get("id").asLong();

        mvc.perform(post("/api/v1.0/messages").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of(
                        "issueId", 1,
                        "content", "x"
                ))))
                .andExpect(status().isBadRequest());

        mvc.perform(get("/api/v1.0/messages"))
                .andExpect(status().isOk());

        mvc.perform(get("/api/v1.0/messages/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("Hello message"))
                .andExpect(jsonPath("$.state").value("APPROVE"));

        mvc.perform(put("/api/v1.0/messages").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of(
                        "id", id,
                        "issueId", 1,
                        "content", "Changed message"
                ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("Changed message"));

        mvc.perform(put("/api/v1.0/messages/" + id).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of(
                        "issueId", 1,
                        "content", "Updated spam message"
                ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("DECLINE"));

        mvc.perform(delete("/api/v1.0/messages/" + id))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/v1.0/messages/" + id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value(40404));
    }
}
