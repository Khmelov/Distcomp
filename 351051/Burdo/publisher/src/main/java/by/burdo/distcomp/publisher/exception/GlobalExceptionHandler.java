package by.burdo.distcomp.publisher.exception;

import by.burdo.distcomp.publisher.dto.response.ErrorResponseTo;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.data.mapping.PropertyReferenceException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorResponseTo> handleApiException(ApiException exception) {
        return buildResponse(exception.getErrorCode(), exception.getMessage());
    }

    @ExceptionHandler(RemoteServiceException.class)
    public ResponseEntity<ErrorResponseTo> handleRemoteService(RemoteServiceException exception) {
        return ResponseEntity.status(exception.getStatus()).body(exception.getError());
    }

    @ExceptionHandler(ResourceAccessException.class)
    public ResponseEntity<ErrorResponseTo> handleServiceUnavailable(ResourceAccessException exception) {
        return buildResponse(ErrorCode.SERVICE_UNAVAILABLE, "Discussion service is unavailable");
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponseTo> handleConstraintViolation(ConstraintViolationException exception) {
        String message = exception.getConstraintViolations().stream()
                .map(violation -> fieldName(violation) + ": " + violation.getMessage())
                .sorted()
                .collect(Collectors.joining("; "));
        return buildResponse(ErrorCode.VALIDATION_FAILED, message);
    }

    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class,
            BindException.class,
            PropertyReferenceException.class,
            InvalidDataAccessApiUsageException.class
    })
    public ResponseEntity<ErrorResponseTo> handleMalformedRequest(Exception exception) {
        return buildResponse(ErrorCode.MALFORMED_REQUEST, "Malformed request: " + exception.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponseTo> handleDataIntegrityViolation(DataIntegrityViolationException exception) {
        return buildResponse(ErrorCode.CONSTRAINT_VIOLATION, "Data integrity constraint violated");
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

    private static String fieldName(ConstraintViolation<?> violation) {
        String name = "";
        for (Path.Node node : violation.getPropertyPath()) {
            name = node.getName();
        }
        return name;
    }

    private static ResponseEntity<ErrorResponseTo> buildResponse(ErrorCode errorCode, String message) {
        return ResponseEntity.status(errorCode.getStatus())
                .body(new ErrorResponseTo(message, errorCode.getCode()));
    }
}
