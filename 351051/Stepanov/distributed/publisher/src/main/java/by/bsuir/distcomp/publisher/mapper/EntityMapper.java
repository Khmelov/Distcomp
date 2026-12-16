package by.bsuir.distcomp.publisher.mapper;

/**
 * Обобщённый интерфейс преобразования DTO ↔ сущность.
 * @param <E> тип сущности, <Q> тип запроса, <S> тип ответа
 */
public interface EntityMapper<E, Q, S> {

    E toEntity(Q request);

    S toResponse(E entity);

    void update(E entity, Q request);
}
