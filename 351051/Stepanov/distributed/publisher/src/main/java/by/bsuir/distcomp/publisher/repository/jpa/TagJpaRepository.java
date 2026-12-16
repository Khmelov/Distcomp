package by.bsuir.distcomp.publisher.repository.jpa;

import by.bsuir.distcomp.publisher.entity.Tag;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TagJpaRepository extends JpaRepository<Tag, Long>,
        org.springframework.data.jpa.repository.JpaSpecificationExecutor<Tag> {

    Optional<Tag> findByName(String name);

    /** Метки заданной истории (Task310, дополнительные функции). */
    @Query("select tag from Story t join t.tags tag where t.id = :storyId")
    List<Tag> findByStoryId(@Param("storyId") Long storyId);
}
