package by.bsuir.distcomp.discussion.repository;

import by.bsuir.distcomp.discussion.entity.Notice;
import org.springframework.data.cassandra.repository.CassandraRepository;
import java.util.List;

public interface NoticeRepository extends CassandraRepository<Notice, Long> {
    List<Notice> findByStoryId(Long storyId);
}
