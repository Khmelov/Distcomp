package by.bsuir.discussion.service;

import by.bsuir.discussion.exception.ApiException;
import jakarta.validation.Validator;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

@Component
class RequestValidation {
    private final Validator validator;

    RequestValidation(Validator validator) {
        this.validator = validator;
    }

    void validate(Object request) {
        var violations = validator.validate(request);
        if (!violations.isEmpty()) {
            String message = violations.stream()
                    .map(violation -> violation.getPropertyPath() + " " + violation.getMessage())
                    .sorted()
                    .collect(Collectors.joining(", "));
            throw new ApiException(40001, message);
        }
    }

    void requireId(Long id) {
        if (id == null) {
            throw new ApiException(40001, "id is required for update");
        }
    }
}
