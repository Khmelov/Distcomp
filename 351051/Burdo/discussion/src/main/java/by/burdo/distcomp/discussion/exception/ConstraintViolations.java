package by.burdo.distcomp.discussion.exception;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;

import java.util.stream.Collectors;

public final class ConstraintViolations {

    private ConstraintViolations() {
    }

    public static String describe(ConstraintViolationException exception) {
        return exception.getConstraintViolations().stream()
                .map(violation -> fieldName(violation) + ": " + violation.getMessage())
                .sorted()
                .collect(Collectors.joining("; "));
    }

    private static String fieldName(ConstraintViolation<?> violation) {
        String name = "";
        for (Path.Node node : violation.getPropertyPath()) {
            name = node.getName();
        }
        return name;
    }
}
