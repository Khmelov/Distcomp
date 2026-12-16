package by.burdo.distcomp.publisher.repository;

import by.burdo.distcomp.publisher.model.Editor;

import java.util.Optional;

public interface EditorRepository extends BaseRepository<Editor> {

    Optional<Editor> findByLogin(String login);
}
