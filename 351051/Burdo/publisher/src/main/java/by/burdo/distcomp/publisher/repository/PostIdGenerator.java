package by.burdo.distcomp.publisher.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class PostIdGenerator {

    private static final String NEXT_ID_QUERY = "SELECT nextval('distcomp.post_id_seq')";

    private final JdbcTemplate jdbcTemplate;

    public PostIdGenerator(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public long nextId() {
        return jdbcTemplate.queryForObject(NEXT_ID_QUERY, Long.class);
    }
}
