package by.burdo.distcomp.repository;

import by.burdo.distcomp.model.Post;

import java.util.List;

public interface PostRepository extends CrudRepository<Post> {

    List<Post> findByNewsId(Long newsId);
}
