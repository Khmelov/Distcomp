package by.burdo.distcomp.repository.inmemory;

import by.burdo.distcomp.model.Editor;
import by.burdo.distcomp.repository.EditorRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class InMemoryEditorRepository extends InMemoryCrudRepository<Editor> implements EditorRepository {

    @Override
    public Optional<Editor> findByLogin(String login) {
        return findFirstMatching(editor -> editor.getLogin().equals(login));
    }
}
