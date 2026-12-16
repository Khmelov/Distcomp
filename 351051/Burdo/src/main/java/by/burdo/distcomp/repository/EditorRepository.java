package by.burdo.distcomp.repository;

import by.burdo.distcomp.model.Editor;

import java.util.Optional;

public interface EditorRepository extends CrudRepository<Editor> {

    Optional<Editor> findByLogin(String login);
}
