package by.burdo.distcomp.discussion.model;

import org.springframework.data.cassandra.core.cql.Ordering;
import org.springframework.data.cassandra.core.cql.PrimaryKeyType;
import org.springframework.data.cassandra.core.mapping.Column;
import org.springframework.data.cassandra.core.mapping.PrimaryKeyColumn;
import org.springframework.data.cassandra.core.mapping.Table;

@Table("tbl_post_by_news")
public class PostByNews {

    @PrimaryKeyColumn(name = "news_id", type = PrimaryKeyType.PARTITIONED)
    private Long newsId;

    @PrimaryKeyColumn(name = "id", ordinal = 0, type = PrimaryKeyType.CLUSTERED, ordering = Ordering.ASCENDING)
    private Long id;

    @Column("content")
    private String content;

    @Column("state")
    private PostState state;

    public static PostByNews of(Post post) {
        PostByNews postByNews = new PostByNews();
        postByNews.newsId = post.getNewsId();
        postByNews.id = post.getId();
        postByNews.content = post.getContent();
        postByNews.state = post.getState();
        return postByNews;
    }

    public Post toPost() {
        Post post = new Post();
        post.setId(id);
        post.setNewsId(newsId);
        post.setContent(content);
        post.setState(state);
        return post;
    }

    public Long getNewsId() {
        return newsId;
    }

    public Long getId() {
        return id;
    }

    public String getContent() {
        return content;
    }

    public PostState getState() {
        return state;
    }
}
