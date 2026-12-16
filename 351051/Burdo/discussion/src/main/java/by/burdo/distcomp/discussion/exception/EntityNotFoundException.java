package by.burdo.distcomp.discussion.exception;

public class EntityNotFoundException extends RuntimeException {

    public EntityNotFoundException(String entityName, Long id) {
        super("%s with id %d not found".formatted(entityName, id));
    }
}
