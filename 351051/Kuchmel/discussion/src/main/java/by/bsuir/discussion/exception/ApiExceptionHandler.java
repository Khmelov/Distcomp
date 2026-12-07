package by.bsuir.discussion.exception;

import org.springframework.http.HttpHeaders;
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
