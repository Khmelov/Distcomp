package by.bsuir.distcomp.publisher.repository;

import by.bsuir.distcomp.publisher.entity.Tag;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

@Repository
@Profile("inmemory")
public class InMemoryTagRepository extends InMemoryRepository<Tag> {
}
