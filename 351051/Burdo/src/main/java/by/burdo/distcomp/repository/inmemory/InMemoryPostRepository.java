package by.burdo.distcomp.repository.inmemory;

import by.burdo.distcomp.model.Post;
import by.burdo.distcomp.repository.PostRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class InMemoryPostRepository extends InMemoryCrudRepository<Post> implements PostRepository {

    @Override
    public List<Post> findByNewsId(Long newsId) {
        return findAllMatching(post -> post.getNewsId().equals(newsId));
    }
}
