package by.burdo.distcomp.publisher.exception;

public class DuplicateValueException extends ApiException {

    public DuplicateValueException(String entityName, String field, String value) {
        super(ErrorCode.DUPLICATE_VALUE, "%s with %s '%s' already exists".formatted(entityName, field, value));
    }
}
