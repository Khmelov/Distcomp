package by.burdo.distcomp.discussion.repository;

import by.burdo.distcomp.discussion.model.Post;

import java.util.List;
import java.util.Optional;

public interface PostRepository {

    Post insert(Post post);

    Post update(Post previous, Post current);

    Optional<Post> findById(Long id);

    List<Post> findAll();

    List<Post> findByNewsId(Long newsId);

    void delete(Post post);

    void deleteByNewsId(Long newsId);
}
