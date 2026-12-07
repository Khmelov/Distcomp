package by.bsuir.task310.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.postgresql.util.PSQLException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorResponse> handleApiException(ApiException exception) {
        return ResponseEntity.status(exception.status())
                .body(new ErrorResponse(exception.getMessage(), exception.code()));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleIntegrityViolation(
            DataIntegrityViolationException exception, HttpServletRequest request) {
        boolean creating = HttpMethod.POST.matches(request.getMethod());
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof PSQLException postgres && postgres.getServerErrorMessage() != null) {
                String constraint = postgres.getServerErrorMessage().getConstraint();
                ApiException error = switch (constraint == null ? "" : constraint) {
                    case "uq_user_login" -> new ApiException(creating ? 40301 : 40901, "User login already exists");
                    case "uq_issue_title" -> new ApiException(creating ? 40302 : 40902, "Issue title already exists");
                    case "uq_tag_name" -> new ApiException(40903, "Tag name already exists");
                    case "fk_issue_user" -> new ApiException(40911, "User has issues or no longer exists");
                    case "fk_post_issue" -> new ApiException(40912, "Issue has posts or no longer exists");
                    case "fk_issue_tag_tag" -> new ApiException(40913, "Tag is linked to an issue");
                    default -> switch (postgres.getSQLState()) {
                        case "23502", "23514" -> new ApiException(40001, "Invalid data for storage");
                        default -> new ApiException(40900, "Data integrity conflict");
                    };
                };
                return handleApiException(error);
            }
        }
        return handleApiException(new ApiException(40900, "Data integrity conflict"));
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<ErrorResponse> handleConcurrentChange() {
        return handleApiException(new ApiException(40900, "Resource changed concurrently"));
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception exception, Object body, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        if (exception instanceof HttpMessageNotReadableException) {
            return new ResponseEntity<>(new ErrorResponse("Invalid or missing JSON body", 40002), headers, status);
        }
        if (exception instanceof MethodArgumentTypeMismatchException mismatch) {
            String message = "Invalid value for parameter '" + mismatch.getName() + "'";
            return new ResponseEntity<>(new ErrorResponse(message, 40003), headers, status);
        }
        if (status.is4xxClientError()) {
            String message = org.springframework.http.HttpStatus.valueOf(status.value()).getReasonPhrase();
            return new ResponseEntity<>(new ErrorResponse(message, status.value() * 100), headers, status);
        }
        return super.handleExceptionInternal(exception, body, headers, status, request);
    }

    public record ErrorResponse(String errorMessage, int errorCode) {
    }
}
