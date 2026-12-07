package by.bsuir.task310.repository;

import by.bsuir.task310.entity.Issue;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface IssueRepository extends CrudRepository<Issue, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select issue from Issue issue where issue.id = :id")
    Optional<Issue> findForUpdate(@Param("id") long id);

    boolean existsByTitle(String title);

    boolean existsByTitleAndIdNot(String title, long id);

    boolean existsByUser_Id(long userId);
}
