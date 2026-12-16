package by.burdo.distcomp.publisher.client;

import by.burdo.distcomp.publisher.dto.request.PostRequestTo;
import by.burdo.distcomp.publisher.dto.response.ErrorResponseTo;
import by.burdo.distcomp.publisher.dto.response.PostResponseTo;
import by.burdo.distcomp.publisher.dto.response.PostState;
import by.burdo.distcomp.publisher.exception.RemoteServiceException;
import org.springframework.http.HttpStatus;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Stands in for the discussion service in publisher tests and answers the way it does.
 */
public class InMemoryDiscussionClient implements DiscussionClient {

    private final Map<Long, PostResponseTo> posts = new ConcurrentHashMap<>();
    private volatile PostState moderationResult = PostState.APPROVE;

    /**
     * State that created and updated posts get, as if moderation had produced it.
     */
    public void setModerationResult(PostState moderationResult) {
        this.moderationResult = moderationResult;
    }

    /**
     * Changes a post behind the publisher's back, the way a direct write to the discussion module does.
     */
    public void overwrite(PostResponseTo post) {
        posts.put(post.id(), post);
    }

    @Override
    public List<PostResponseTo> findAll() {
        return posts.values().stream().sorted(Comparator.comparing(PostResponseTo::id)).toList();
    }

    @Override
    public List<PostResponseTo> findByNewsId(Long newsId) {
        return findAll().stream().filter(post -> post.newsId().equals(newsId)).toList();
    }

    @Override
    public PostResponseTo findById(Long id) {
        PostResponseTo post = posts.get(id);
        if (post == null) {
            throw notFound(id);
        }
        return post;
    }

    @Override
    public PostResponseTo create(Long id, PostRequestTo request) {
        PostResponseTo post = new PostResponseTo(id, request.newsId(), request.content(), moderationResult);
        posts.put(id, post);
        return post;
    }

    @Override
    public PostResponseTo update(Long id, PostRequestTo request) {
        findById(id);
        PostResponseTo post = new PostResponseTo(id, request.newsId(), request.content(), moderationResult);
        posts.put(id, post);
        return post;
    }

    @Override
    public void delete(Long id) {
        if (posts.remove(id) == null) {
            throw notFound(id);
        }
    }

    @Override
    public void deleteByNewsId(Long newsId) {
        posts.values().removeIf(post -> post.newsId().equals(newsId));
    }

    private static RemoteServiceException notFound(Long id) {
        return new RemoteServiceException(HttpStatus.NOT_FOUND,
                new ErrorResponseTo("Post with id %d not found".formatted(id), 40401));
    }
}
