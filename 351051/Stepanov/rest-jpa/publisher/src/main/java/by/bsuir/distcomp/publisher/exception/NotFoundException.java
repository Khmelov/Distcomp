package by.bsuir.distcomp.publisher.exception;

/** Запрошенный ресурс не найден — приводит к коду 404. */
public class NotFoundException extends RuntimeException {
    public NotFoundException(String entity, Long id) {
        super("%s with id=%d not found".formatted(entity, id));
    }
}
