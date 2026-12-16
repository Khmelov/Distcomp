package by.bsuir.distcomp.publisher.repository;

import java.util.List;
import java.util.Optional;

/**
 * Обобщённый интерфейс слоя хранения (Task310).
 * Реализуется как InMemory-хранилищем, так и адаптером над Spring Data JPA.
 */
public interface GenericRepository<T, ID> {

    T save(T entity);

    Optional<T> findById(ID id);

    List<T> findAll();

    List<T> select(String field, Selection selection);

    boolean deleteById(ID id);

    boolean existsById(ID id);
}
