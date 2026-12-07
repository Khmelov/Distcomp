package by.bsuir.task310.repository;

import by.bsuir.task310.entity.Post;

public interface PostRepository extends CrudRepository<Post, Long> {
    boolean existsByIssue_Id(long issueId);
}
