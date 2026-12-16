package by.bsuir.distcomp.publisher.repository.jpa;

import by.bsuir.distcomp.publisher.entity.Writer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface WriterJpaRepository extends JpaRepository<Writer, Long>,
        org.springframework.data.jpa.repository.JpaSpecificationExecutor<Writer> {
    Optional<Writer> findByLogin(String login);
}
