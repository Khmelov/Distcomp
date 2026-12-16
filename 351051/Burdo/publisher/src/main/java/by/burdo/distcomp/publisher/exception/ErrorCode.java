package by.burdo.distcomp.publisher.exception;

import org.springframework.http.HttpStatus;

public enum ErrorCode {

    VALIDATION_FAILED(HttpStatus.BAD_REQUEST, 1),
    MALFORMED_REQUEST(HttpStatus.BAD_REQUEST, 2),
    REFERENCE_NOT_FOUND(HttpStatus.BAD_REQUEST, 3),
    DUPLICATE_VALUE(HttpStatus.FORBIDDEN, 1),
    CONSTRAINT_VIOLATION(HttpStatus.FORBIDDEN, 2),
    ENTITY_NOT_FOUND(HttpStatus.NOT_FOUND, 1),
    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, 2),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, 1),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, 1),
    SERVICE_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, 1),
    GATEWAY_TIMEOUT(HttpStatus.GATEWAY_TIMEOUT, 1);

    private final HttpStatus status;
    private final int suffix;

    ErrorCode(HttpStatus status, int suffix) {
        this.status = status;
        this.suffix = suffix;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public int getCode() {
        return status.value() * 100 + suffix;
    }
}
