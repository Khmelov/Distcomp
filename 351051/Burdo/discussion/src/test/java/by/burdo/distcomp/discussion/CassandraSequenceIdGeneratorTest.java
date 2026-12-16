package by.burdo.distcomp.discussion;

import by.burdo.distcomp.discussion.config.PostIdProperties;
import by.burdo.distcomp.discussion.repository.CassandraSequenceIdGenerator;
import com.datastax.oss.driver.api.core.CqlSession;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class CassandraSequenceIdGeneratorTest extends DiscussionTestBase {

    @Autowired
    private CqlSession session;

    @Test
    void generatorsSharingTheSequenceNeverIssueTheSameId() {
        CassandraSequenceIdGenerator first = new CassandraSequenceIdGenerator(session, new PostIdProperties(3));
        CassandraSequenceIdGenerator second = new CassandraSequenceIdGenerator(session, new PostIdProperties(3));

        Set<Long> ids = new HashSet<>();
        for (int i = 0; i < 10; i++) {
            ids.add(first.nextId());
            ids.add(second.nextId());
        }

        assertThat(ids).hasSize(20);
    }

    @Test
    void idsFromOneGeneratorGrow() {
        CassandraSequenceIdGenerator generator = new CassandraSequenceIdGenerator(session, new PostIdProperties(2));

        long previous = generator.nextId();
        for (int i = 0; i < 5; i++) {
            long next = generator.nextId();
            assertThat(next).isGreaterThan(previous);
            previous = next;
        }
    }
}
