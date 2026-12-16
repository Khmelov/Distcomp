package by.burdo.distcomp.publisher.client;

import by.burdo.distcomp.publisher.dto.request.PostRequestTo;
import by.burdo.distcomp.publisher.dto.response.PostResponseTo;

import java.util.List;

public interface DiscussionClient {

    List<PostResponseTo> findAll();

    List<PostResponseTo> findByNewsId(Long newsId);

    PostResponseTo findById(Long id);

    PostResponseTo create(Long id, PostRequestTo request);

    PostResponseTo update(Long id, PostRequestTo request);

    void delete(Long id);

    void deleteByNewsId(Long newsId);
}
