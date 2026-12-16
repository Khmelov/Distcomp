package by.bsuir.distcomp.publisher.exception;

import by.bsuir.distcomp.publisher.dto.ErrorTo;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.stream.Collectors;

/**
 * Единая обработка исключений для всех контроллеров REST.
 * Код ошибки формируется как «HTTP-код * 100 + порядковый номер», как принято в тренажёре.
 */
@RestControllerAdvice
public class RestExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorTo> onValidation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + " " + e.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return ResponseEntity.badRequest().body(new ErrorTo(40001, message));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class,
                       MethodArgumentTypeMismatchException.class, IllegalArgumentException.class,
                       org.springframework.validation.BindException.class})
    public ResponseEntity<ErrorTo> onBadRequest(Exception ex) {
        return ResponseEntity.badRequest().body(new ErrorTo(40002, ex.getMessage()));
    }

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ErrorTo> onNotFound(NotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ErrorTo(40401, ex.getMessage()));
    }

    @ExceptionHandler(DuplicateException.class)
    public ResponseEntity<ErrorTo> onDuplicate(DuplicateException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(new ErrorTo(40301, ex.getMessage()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorTo> onOther(Exception ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorTo(50001, ex.getMessage()));
    }
}
