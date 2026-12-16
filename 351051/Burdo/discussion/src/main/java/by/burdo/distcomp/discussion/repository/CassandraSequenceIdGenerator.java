package by.burdo.distcomp.discussion.repository;

import by.burdo.distcomp.discussion.config.PostIdProperties;
import com.datastax.oss.driver.api.core.ConsistencyLevel;
import com.datastax.oss.driver.api.core.CqlSession;
import com.datastax.oss.driver.api.core.cql.Row;
import com.datastax.oss.driver.api.core.cql.SimpleStatement;
import org.springframework.stereotype.Component;

/**
 * Hands out post identifiers from blocks reserved in tbl_sequence. A block is reserved with a
 * lightweight transaction (compare-and-set), so several discussion instances never get the same id.
 */
@Component
public class CassandraSequenceIdGenerator implements IdGenerator {

    private static final String SEQUENCE_NAME = "post";
    private static final long FIRST_VALUE = 1;

    private final CqlSession session;
    private final int blockSize;
    private long nextValue;
    private long blockEnd;

    public CassandraSequenceIdGenerator(CqlSession session, PostIdProperties properties) {
        this.session = session;
        this.blockSize = properties.blockSize();
    }

    @Override
    public synchronized long nextId() {
        if (nextValue >= blockEnd) {
            reserveBlock();
        }
        return nextValue++;
    }

    private void reserveBlock() {
        while (true) {
            Row row = session.execute(SimpleStatement
                    .newInstance("SELECT next_value FROM tbl_sequence WHERE name = ?", SEQUENCE_NAME)
                    .setConsistencyLevel(ConsistencyLevel.SERIAL)).one();
            long start = row == null ? FIRST_VALUE : row.getLong("next_value");
            boolean reserved = row == null
                    ? session.execute("INSERT INTO tbl_sequence (name, next_value) VALUES (?, ?) IF NOT EXISTS",
                    SEQUENCE_NAME, start + blockSize).wasApplied()
                    : session.execute("UPDATE tbl_sequence SET next_value = ? WHERE name = ? IF next_value = ?",
                    start + blockSize, SEQUENCE_NAME, start).wasApplied();
            if (reserved) {
                nextValue = start;
                blockEnd = start + blockSize;
                return;
            }
        }
    }
}
