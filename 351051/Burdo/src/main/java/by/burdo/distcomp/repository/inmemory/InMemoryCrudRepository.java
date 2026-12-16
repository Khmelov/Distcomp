package by.burdo.distcomp.repository.inmemory;

import by.burdo.distcomp.model.BaseEntity;
import by.burdo.distcomp.repository.CrudRepository;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Predicate;

public abstract class InMemoryCrudRepository<T extends BaseEntity> implements CrudRepository<T> {

    private final Map<Long, T> storage = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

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
        return findAllMatching(entity -> true);
    }

    @Override
    public boolean existsById(Long id) {
        return storage.containsKey(id);
    }

    @Override
    public void deleteById(Long id) {
        storage.remove(id);
    }

    protected List<T> findAllMatching(Predicate<T> condition) {
        return storage.values().stream()
                .filter(condition)
                .sorted(Comparator.comparing(BaseEntity::getId))
                .toList();
    }

    protected Optional<T> findFirstMatching(Predicate<T> condition) {
        return storage.values().stream().filter(condition).findFirst();
    }
}
