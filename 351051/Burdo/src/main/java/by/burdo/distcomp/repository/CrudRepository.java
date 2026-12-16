package by.burdo.distcomp.repository;

import by.burdo.distcomp.model.BaseEntity;

import java.util.List;
import java.util.Optional;

public interface CrudRepository<T extends BaseEntity> {

    T save(T entity);

    Optional<T> findById(Long id);

    List<T> findAll();

    boolean existsById(Long id);

    void deleteById(Long id);
}
