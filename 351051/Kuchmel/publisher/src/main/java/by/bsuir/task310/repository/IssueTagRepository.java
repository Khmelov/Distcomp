package by.bsuir.task310.repository;

import by.bsuir.task310.entity.IssueTag;

import java.util.List;

public interface IssueTagRepository extends CrudRepository<IssueTag, Long> {
    List<IssueTag> findAllByIssue_Id(long issueId);

    boolean existsByTag_Id(long tagId);
}
