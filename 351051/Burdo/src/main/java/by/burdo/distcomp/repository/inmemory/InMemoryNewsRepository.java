package by.burdo.distcomp.repository.inmemory;

import by.burdo.distcomp.model.News;
import by.burdo.distcomp.repository.NewsRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class InMemoryNewsRepository extends InMemoryCrudRepository<News> implements NewsRepository {

    @Override
    public Optional<News> findByTitle(String title) {
        return findFirstMatching(news -> news.getTitle().equals(title));
    }

    @Override
    public List<News> findByEditorId(Long editorId) {
        return findAllMatching(news -> news.getEditorId().equals(editorId));
    }

    @Override
    public List<News> findByStickerId(Long stickerId) {
        return findAllMatching(news -> news.getStickerIds().contains(stickerId));
    }
}
