package by.burdo.distcomp.repository;

import by.burdo.distcomp.model.News;

import java.util.List;
import java.util.Optional;

public interface NewsRepository extends CrudRepository<News> {

    Optional<News> findByTitle(String title);

    List<News> findByEditorId(Long editorId);

    List<News> findByStickerId(Long stickerId);
}
