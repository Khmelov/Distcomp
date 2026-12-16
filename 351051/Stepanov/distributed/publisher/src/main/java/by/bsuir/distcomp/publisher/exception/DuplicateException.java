package by.bsuir.distcomp.publisher.exception;

/** Нарушение уникальности бизнес-ключа — приводит к коду 403. */
public class DuplicateException extends RuntimeException {
    public DuplicateException(String message) {
        super(message);
    }
}
