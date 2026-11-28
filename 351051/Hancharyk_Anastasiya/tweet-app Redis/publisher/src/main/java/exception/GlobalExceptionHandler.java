package com.example.tweetapp.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // 1. Обработка вашего кастомного исключения ApiException
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Map<String, Object>> handleApiException(ApiException ex) {
        // Используем ex.getErrorCode(), а не ex.getCode()
        return ResponseEntity.status(ex.getStatus())
                .body(Map.of("errorCode", ex.getErrorCode(), "errorMessage", ex.getMessage()));
    }

    // 2. Обработка ошибок, которые прилетают от discussion (через RestClient)
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> handleResponseStatus(ResponseStatusException ex) {
        int code = ex.getStatusCode().value() == 404 ? 40404 : 40001;
        return ResponseEntity.status(ex.getStatusCode())
                .body(Map.of("errorCode", code, "errorMessage", ex.getReason()));
    }

    // 3. Обработка ошибок валидации (400)
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException ex) {
        String msg = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + ": " + e.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return ResponseEntity.badRequest().body(Map.of("errorCode", 40001, "errorMessage", msg));
    }

    // 4. Все остальные ошибки (500)
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleInternal(Exception ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("errorCode", 50001, "errorMessage", "Internal server error: " + ex.getMessage()));
    }
}