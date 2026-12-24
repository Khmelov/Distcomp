package org.example.publisher.repository;

import org.example.publisher.model.Editor;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EditorRepository extends JpaRepository<Editor, Long> {

    boolean existsByLogin(String login);

    boolean existsByLoginAndIdNot(String login, Long id);
}
