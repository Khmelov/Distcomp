package by.burdo.distcomp.discussion.repository;

import by.burdo.distcomp.discussion.model.Post;
import by.burdo.distcomp.discussion.model.PostByNews;
import org.springframework.data.cassandra.core.CassandraBatchOperations;
import org.springframework.data.cassandra.core.CassandraOperations;
import org.springframework.data.cassandra.core.query.Query;
import org.springframework.stereotype.Repository;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import static org.springframework.data.cassandra.core.query.Criteria.where;

/**
 * Keeps tbl_post and tbl_post_by_news in step: every change touches both tables in one logged batch.
 */
@Repository
public class CassandraPostRepository implements PostRepository {

    private final CassandraOperations cassandra;

    public CassandraPostRepository(CassandraOperations cassandra) {
        this.cassandra = cassandra;
    }

    @Override
    public Post insert(Post post) {
        cassandra.batchOps()
                .insert(post)
                .insert(PostByNews.of(post))
                .execute();
        return post;
    }

    @Override
    public Post update(Post previous, Post current) {
        CassandraBatchOperations batch = cassandra.batchOps();
        if (!previous.getNewsId().equals(current.getNewsId())) {
            batch.delete(PostByNews.of(previous));
        }
        batch.insert(current)
                .insert(PostByNews.of(current))
                .execute();
        return current;
    }

    @Override
    public Optional<Post> findById(Long id) {
        return Optional.ofNullable(cassandra.selectOneById(id, Post.class));
    }

    @Override
    public List<Post> findAll() {
        return cassandra.select(Query.empty(), Post.class).stream()
                .sorted(Comparator.comparing(Post::getId))
                .toList();
    }

    @Override
    public List<Post> findByNewsId(Long newsId) {
        return cassandra.select(Query.query(where("news_id").is(newsId)), PostByNews.class).stream()
                .map(PostByNews::toPost)
                .toList();
    }

    @Override
    public void delete(Post post) {
        cassandra.batchOps()
                .delete(post)
                .delete(PostByNews.of(post))
                .execute();
    }

    @Override
    public void deleteByNewsId(Long newsId) {
        List<Post> posts = findByNewsId(newsId);
        if (posts.isEmpty()) {
            return;
        }
        CassandraBatchOperations batch = cassandra.batchOps().delete(posts);
        batch.delete(posts.stream().map(PostByNews::of).toList());
        batch.execute();
    }
}
