package by.burdo.distcomp.repository;

import by.burdo.distcomp.model.Editor;

import java.util.Optional;

public interface EditorRepository extends BaseRepository<Editor> {

    Optional<Editor> findByLogin(String login);
}
