package by.bsuir.task310.repository;

import by.bsuir.task310.entity.Tag;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface TagRepository extends CrudRepository<Tag, Long> {
    @Modifying
    @Query(value = "LOCK TABLE distcomp.tbl_tag IN SHARE ROW EXCLUSIVE MODE", nativeQuery = true)
    void lockForLinkChanges();

    Optional<Tag> findByName(String name);

    boolean existsByName(String name);

    boolean existsByNameAndIdNot(String name, long id);
}
