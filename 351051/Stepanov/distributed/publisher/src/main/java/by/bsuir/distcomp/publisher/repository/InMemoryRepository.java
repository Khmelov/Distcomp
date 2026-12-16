package by.bsuir.distcomp.publisher.repository;

import by.bsuir.distcomp.publisher.entity.BaseEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * InMemory-реализация обобщённого хранилища на основе ConcurrentHashMap (Task310).
 * Идентификаторы выдаются последовательно, потокобезопасно.
 */
public abstract class InMemoryRepository<T extends BaseEntity> implements GenericRepository<T, Long> {

    private final Map<Long, T> storage = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong(0);

    @Override
    public T save(T entity) {
        if (entity.getId() == null) {
            entity.setId(sequence.incrementAndGet());
        }
        storage.put(entity.getId(), entity);
        return entity;
    }

    @Override
    public Optional<T> findById(Long id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public List<T> findAll() {
        return new ArrayList<>(storage.values());
    }

    @Override
    public List<T> select(String field, Selection selection) {
        var page = selection.request();
        var order = java.util.Comparator.comparing(BaseEntity::getId);
        String q = selection.q() == null ? "" : selection.q().toLowerCase(java.util.Locale.ROOT);
        return storage.values().stream()
                .filter(row -> q.isEmpty() || String.valueOf(new org.springframework.beans.BeanWrapperImpl(row)
                        .getPropertyValue(field)).toLowerCase(java.util.Locale.ROOT).contains(q))
                .sorted(page.getSort().getOrderFor("id").isAscending() ? order : order.reversed())
                .skip(page.getOffset()).limit(page.getPageSize()).toList();
    }

    @Override
    public boolean deleteById(Long id) {
        return storage.remove(id) != null;
    }

    @Override
    public boolean existsById(Long id) {
        return storage.containsKey(id);
    }

    protected Map<Long, T> storage() {
        return storage;
    }
}
