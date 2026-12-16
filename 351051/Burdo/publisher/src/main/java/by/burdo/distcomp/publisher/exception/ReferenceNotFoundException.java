package by.burdo.distcomp.publisher.exception;

public class ReferenceNotFoundException extends ApiException {

    public ReferenceNotFoundException(String entityName, Long id) {
        super(ErrorCode.REFERENCE_NOT_FOUND, "Referenced %s with id %d does not exist".formatted(entityName, id));
    }
}
