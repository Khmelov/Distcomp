package by.burdo.distcomp.discussion.exception;

import by.burdo.distcomp.discussion.dto.response.ErrorResponseTo;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorResponseTo> handleApiException(ApiException exception) {
        return buildResponse(exception.getErrorCode(), exception.getMessage());
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponseTo> handleConstraintViolation(ConstraintViolationException exception) {
        return buildResponse(ErrorCode.VALIDATION_FAILED, ConstraintViolations.describe(exception));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ErrorResponseTo> handleMalformedRequest(Exception exception) {
        return buildResponse(ErrorCode.MALFORMED_REQUEST, "Malformed request: " + exception.getMessage());
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponseTo> handleNoResource(NoResourceFoundException exception) {
        return buildResponse(ErrorCode.RESOURCE_NOT_FOUND, "Resource /" + exception.getResourcePath() + " not found");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponseTo> handleMethodNotSupported(HttpRequestMethodNotSupportedException exception) {
        return buildResponse(ErrorCode.METHOD_NOT_ALLOWED, exception.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponseTo> handleUnexpected(Exception exception) {
        return buildResponse(ErrorCode.INTERNAL_ERROR, "Internal server error");
    }

    private static ResponseEntity<ErrorResponseTo> buildResponse(ErrorCode errorCode, String message) {
        return ResponseEntity.status(errorCode.getStatus())
                .body(new ErrorResponseTo(message, errorCode.getCode()));
    }
}
