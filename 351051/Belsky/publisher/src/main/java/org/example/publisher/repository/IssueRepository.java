package org.example.publisher.repository;

import org.example.publisher.model.Issue;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IssueRepository extends JpaRepository<Issue, Long> {

    boolean existsByTitle(String title);

    boolean existsByTitleAndIdNot(String title, Long id);

    boolean existsByLabelsId(Long labelId);

    List<Issue> findByEditorId(Long editorId);
}
