package by.burdo.distcomp.repository;

import by.burdo.distcomp.model.Post;
import org.springframework.data.domain.Sort;

import java.util.List;

public interface PostRepository extends BaseRepository<Post> {

    List<Post> findByNewsId(Long newsId, Sort sort);
}
