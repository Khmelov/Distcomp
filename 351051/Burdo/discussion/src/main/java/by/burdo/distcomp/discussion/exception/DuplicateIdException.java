package by.burdo.distcomp.discussion.exception;

public class DuplicateIdException extends ApiException {

    public DuplicateIdException(String entityName, Long id) {
        super(ErrorCode.DUPLICATE_VALUE, "%s with id %d already exists".formatted(entityName, id));
    }
}
