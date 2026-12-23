package org.example.publisher.repository;

import java.util.List;
import java.util.Optional;

public interface CrudRepository<T> {

    List<T> findAll();

    Optional<T> findById(Long id);

    T save(T entity);

    T update(T entity);

    boolean deleteById(Long id);

    boolean existsById(Long id);
}
