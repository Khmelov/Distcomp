package by.bsuir.distcomp.publisher.repository.jpa;

import by.bsuir.distcomp.publisher.entity.Notice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NoticeJpaRepository extends JpaRepository<Notice, Long>,
        org.springframework.data.jpa.repository.JpaSpecificationExecutor<Notice> {
    List<Notice> findByStoryId(Long storyId);
}
