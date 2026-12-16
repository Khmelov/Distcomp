package by.bsuir.distcomp.publisher.config;

import by.bsuir.distcomp.publisher.entity.*;
import by.bsuir.distcomp.publisher.repository.GenericRepository;
import by.bsuir.distcomp.publisher.repository.jpa.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.data.jpa.repository.JpaRepository;

import by.bsuir.distcomp.publisher.repository.Selection;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.domain.Specification;
import java.util.List;
import java.util.Optional;

/**
 * Адаптер Spring Data JPA к обобщённому интерфейсу хранения (Task320).
 * Благодаря адаптеру слой сервисов не зависит от способа хранения:
 * в профиле «inmemory» подставляется InMemory-реализация, в профиле «jpa» — эта.
 */
@Configuration
@Profile("jpa")
public class JpaRepositoryConfig {

    private static <T extends BaseEntity, R extends JpaRepository<T, Long> & JpaSpecificationExecutor<T>>
    GenericRepository<T, Long> adapt(R delegate) {
        return new GenericRepository<>() {
            @Override public T save(T entity) { return delegate.save(entity); }
            @Override public Optional<T> findById(Long id) { return delegate.findById(id); }
            @Override public List<T> findAll() { return delegate.findAll(); }
            @Override public List<T> select(String field, Selection selection) {
                Specification<T> filter = (root, query, cb) -> selection.q() == null
                        ? cb.conjunction()
                        : cb.gt(cb.locate(cb.lower(root.get(field)),
                                          selection.q().toLowerCase(java.util.Locale.ROOT)), 0);
                return delegate.findAll(filter, selection.request()).getContent();
            }
            @Override public boolean existsById(Long id) { return delegate.existsById(id); }
            @Override public boolean deleteById(Long id) {
                if (!delegate.existsById(id)) {
                    return false;
                }
                delegate.deleteById(id);
                return true;
            }
        };
    }

    @Bean public GenericRepository<Writer, Long> writerRepository(WriterJpaRepository r) { return adapt(r); }
    @Bean public GenericRepository<Story, Long> storyRepository(StoryJpaRepository r) { return adapt(r); }
    @Bean public GenericRepository<Tag, Long> tagRepository(TagJpaRepository r) { return adapt(r); }
    @Bean public GenericRepository<Notice, Long> noticeRepository(NoticeJpaRepository r) { return adapt(r); }
}
