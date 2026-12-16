package by.bsuir.distcomp.publisher.repository;

import by.bsuir.distcomp.publisher.entity.Notice;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

@Repository
@Profile("inmemory")
public class InMemoryNoticeRepository extends InMemoryRepository<Notice> {
}
