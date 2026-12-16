package by.burdo.distcomp.publisher.client;

import by.burdo.distcomp.publisher.dto.request.PostRequestTo;
import by.burdo.distcomp.publisher.dto.response.PostResponseTo;
import by.burdo.distcomp.publisher.exception.RemoteServiceException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withNoContent;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class RestDiscussionClientTest {

    private static final String BASE_URL = "http://discussion/api/v1.0";
    private static final String POST_JSON = "{\"id\":5,\"newsId\":7,\"content\":\"Text\"}";

    private MockRestServiceServer server;
    private RestDiscussionClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = new RestDiscussionClient(builder, BASE_URL, new ObjectMapper());
    }

    @Test
    void createSendsRequestAndReturnsPost() {
        server.expect(requestTo(BASE_URL + "/posts"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("{\"newsId\":7,\"content\":\"Text\"}"))
                .andRespond(withStatus(HttpStatus.CREATED).contentType(MediaType.APPLICATION_JSON).body(POST_JSON));

        PostResponseTo post = client.create(new PostRequestTo(null, 7L, "Text"));

        assertThat(post).isEqualTo(new PostResponseTo(5L, 7L, "Text"));
        server.verify();
    }

    @Test
    void readOperationsUseExpectedUrls() {
        server.expect(requestTo(BASE_URL + "/posts")).andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("[" + POST_JSON + "]", MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE_URL + "/posts?newsId=7")).andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("[" + POST_JSON + "]", MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE_URL + "/posts/5")).andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(POST_JSON, MediaType.APPLICATION_JSON));

        assertThat(client.findAll()).hasSize(1);
        assertThat(client.findByNewsId(7L)).extracting(PostResponseTo::id).containsExactly(5L);
        assertThat(client.findById(5L).content()).isEqualTo("Text");
        server.verify();
    }

    @Test
    void writeOperationsUseExpectedUrls() {
        server.expect(requestTo(BASE_URL + "/posts/5")).andExpect(method(HttpMethod.PUT))
                .andRespond(withSuccess(POST_JSON, MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE_URL + "/posts/5")).andExpect(method(HttpMethod.DELETE))
                .andRespond(withNoContent());
        server.expect(requestTo(BASE_URL + "/posts?newsId=7")).andExpect(method(HttpMethod.DELETE))
                .andRespond(withNoContent());

        assertThat(client.update(5L, new PostRequestTo(5L, 7L, "Text")).id()).isEqualTo(5L);
        client.delete(5L);
        client.deleteByNewsId(7L);
        server.verify();
    }

    @Test
    void errorResponseIsPassedThrough() {
        server.expect(requestTo(BASE_URL + "/posts/9"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"errorMessage\":\"Post with id 9 not found\",\"errorCode\":40401}"));

        assertThatThrownBy(() -> client.findById(9L))
                .isInstanceOfSatisfying(RemoteServiceException.class, exception -> {
                    assertThat(exception.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    assertThat(exception.getError().errorCode()).isEqualTo(40401);
                    assertThat(exception.getError().errorMessage()).isEqualTo("Post with id 9 not found");
                });
    }

    @Test
    void errorWithoutJsonBodyGetsGenericMessage() {
        server.expect(requestTo(BASE_URL + "/posts/9"))
                .andRespond(withStatus(HttpStatus.BAD_GATEWAY).body("gateway down"));

        assertThatThrownBy(() -> client.findById(9L))
                .isInstanceOfSatisfying(RemoteServiceException.class, exception -> {
                    assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_GATEWAY);
                    assertThat(exception.getError().errorCode()).isEqualTo(50200);
                });
    }

    @Test
    void unreachableServiceRaisesResourceAccessException() {
        server.expect(requestTo(BASE_URL + "/posts"))
                .andRespond(withException(new IOException("Connection refused")));

        assertThatThrownBy(() -> client.findAll()).isInstanceOf(ResourceAccessException.class);
    }
}
