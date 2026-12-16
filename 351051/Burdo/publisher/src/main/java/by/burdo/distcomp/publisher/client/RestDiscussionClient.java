package by.burdo.distcomp.publisher.client;

import by.burdo.distcomp.publisher.dto.request.PostRequestTo;
import by.burdo.distcomp.publisher.dto.response.ErrorResponseTo;
import by.burdo.distcomp.publisher.dto.response.PostResponseTo;
import by.burdo.distcomp.publisher.exception.RemoteServiceException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.util.List;

public class RestDiscussionClient implements DiscussionClient {

    private static final String POSTS = "/posts";
    private static final String POST_BY_ID = "/posts/{id}";
    private static final ParameterizedTypeReference<List<PostResponseTo>> POST_LIST = new ParameterizedTypeReference<>() {
    };

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public RestDiscussionClient(RestClient.Builder builder, String baseUrl, ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.restClient = builder
                .baseUrl(baseUrl)
                .defaultStatusHandler(HttpStatusCode::isError, (request, response) -> {
                    throw toRemoteException(response);
                })
                .build();
    }

    @Override
    public List<PostResponseTo> findAll() {
        return restClient.get().uri(POSTS).retrieve().body(POST_LIST);
    }

    @Override
    public List<PostResponseTo> findByNewsId(Long newsId) {
        return restClient.get()
                .uri(uri -> uri.path(POSTS).queryParam("newsId", newsId).build())
                .retrieve()
                .body(POST_LIST);
    }

    @Override
    public PostResponseTo findById(Long id) {
        return restClient.get().uri(POST_BY_ID, id).retrieve().body(PostResponseTo.class);
    }

    @Override
    public PostResponseTo create(PostRequestTo request) {
        return restClient.post()
                .uri(POSTS)
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(PostResponseTo.class);
    }

    @Override
    public PostResponseTo update(Long id, PostRequestTo request) {
        return restClient.put()
                .uri(POST_BY_ID, id)
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(PostResponseTo.class);
    }

    @Override
    public void delete(Long id) {
        restClient.delete().uri(POST_BY_ID, id).retrieve().toBodilessEntity();
    }

    @Override
    public void deleteByNewsId(Long newsId) {
        restClient.delete()
                .uri(uri -> uri.path(POSTS).queryParam("newsId", newsId).build())
                .retrieve()
                .toBodilessEntity();
    }

    private RemoteServiceException toRemoteException(ClientHttpResponse response) throws IOException {
        HttpStatusCode status = response.getStatusCode();
        ErrorResponseTo error;
        try {
            error = objectMapper.readValue(response.getBody(), ErrorResponseTo.class);
        } catch (IOException exception) {
            error = new ErrorResponseTo("Discussion service responded with status " + status.value(),
                    status.value() * 100);
        }
        return new RemoteServiceException(status, error);
    }
}
