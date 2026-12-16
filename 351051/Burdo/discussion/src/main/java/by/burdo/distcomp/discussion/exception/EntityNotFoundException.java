package by.burdo.distcomp.discussion.exception;

public class EntityNotFoundException extends ApiException {

    public EntityNotFoundException(String entityName, Long id) {
        super(ErrorCode.ENTITY_NOT_FOUND, "%s with id %d not found".formatted(entityName, id));
    }
}
