package by.bsuir.discussion.repository;

import by.bsuir.discussion.dto.PostState;
import by.bsuir.discussion.entity.Post;
import com.datastax.oss.driver.api.core.CqlSession;
import com.datastax.oss.driver.api.core.cql.PreparedStatement;
import com.datastax.oss.driver.api.core.cql.Row;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
@DependsOn("cassandraLiquibase")
public class PostRepository {
    private final CqlSession session;
    private final PreparedStatement reserveId;
    private final PreparedStatement reservation;
    private final PreparedStatement markMaterialized;
    private final PreparedStatement insert;
    private final PreparedStatement byId;
    private final PreparedStatement all;
    private final PreparedStatement byIssue;
    private final PreparedStatement update;
    private final PreparedStatement move;
    private final PreparedStatement delete;

    public PostRepository(CqlSession session) {
        this.session = session;
        reserveId = session.prepare("INSERT INTO distcomp.tbl_post_id (id, issue_id) VALUES (?, ?) IF NOT EXISTS");
        reservation = session.prepare("SELECT issue_id, write_done FROM distcomp.tbl_post_id WHERE id = ?");
        markMaterialized = session.prepare("UPDATE distcomp.tbl_post_id SET write_done = true WHERE id = ?");
        insert = session.prepare("""
                INSERT INTO distcomp.tbl_post (country, issue_id, id, content, state) VALUES (?, ?, ?, ?, ?) IF NOT EXISTS
                """);
        byId = session.prepare("SELECT * FROM distcomp.tbl_post WHERE country = ? AND id = ?");
        all = session.prepare("SELECT * FROM distcomp.tbl_post WHERE country = ?");
        byIssue = session.prepare("SELECT id FROM distcomp.tbl_post WHERE country = ? AND issue_id = ? LIMIT 1");
        update = session.prepare("""
                UPDATE distcomp.tbl_post SET content = ?, state = ? WHERE country = ? AND issue_id = ? AND id = ? IF EXISTS
                """);
        move = session.prepare("""
                BEGIN BATCH
                    DELETE FROM distcomp.tbl_post WHERE country = ? AND issue_id = ? AND id = ? IF EXISTS;
                    INSERT INTO distcomp.tbl_post (country, issue_id, id, content, state) VALUES (?, ?, ?, ?, ?);
                APPLY BATCH
                """);
        delete = session.prepare("DELETE FROM distcomp.tbl_post WHERE country = ? AND issue_id = ? AND id = ? IF EXISTS");
    }

    public boolean reserveId(long id, long issueId) {
        return session.execute(reserveId.bind(id, issueId)).wasApplied();
    }

    public Optional<Reservation> reservation(long id) {
        return Optional.ofNullable(session.execute(reservation.bind(id)).one())
                .map(row -> new Reservation(row.isNull("issue_id") ? null : row.getLong("issue_id"),
                        !row.isNull("write_done") && row.getBoolean("write_done")));
    }

    public void markMaterialized(long id) {
        session.execute(markMaterialized.bind(id));
    }

    public void insertIfAbsent(Post post) {
        session.execute(insert.bind(post.country(), post.issueId(), post.id(), post.content(), post.state().name()));
    }

    public Optional<Post> findById(String country, long id) {
        return Optional.ofNullable(session.execute(byId.bind(country, id)).one()).map(PostRepository::read);
    }

    public List<Post> findAll(String country) {
        List<Post> posts = new ArrayList<>();
        for (Row row : session.execute(all.bind(country))) {
            posts.add(read(row));
        }
        return posts;
    }

    public boolean hasPosts(String country, long issueId) {
        return session.execute(byIssue.bind(country, issueId)).one() != null;
    }

    public boolean update(Post previous, Post replacement) {
        if (previous.issueId() == replacement.issueId()) {
            return session.execute(update.bind(replacement.content(), replacement.state().name(), previous.country(),
                    previous.issueId(), previous.id())).wasApplied();
        }
        return session.execute(move.bind(previous.country(), previous.issueId(), previous.id(),
                replacement.country(), replacement.issueId(), replacement.id(), replacement.content(), replacement.state().name())).wasApplied();
    }

    public boolean delete(Post post) {
        return session.execute(delete.bind(post.country(), post.issueId(), post.id())).wasApplied();
    }

    private static Post read(Row row) {
        String state = row.getString("state");
        return new Post(row.getString("country"), row.getLong("issue_id"), row.getLong("id"), row.getString("content"),
                state == null ? PostState.APPROVE : PostState.valueOf(state));
    }

    public record Reservation(Long issueId, boolean materialized) {
    }
}
