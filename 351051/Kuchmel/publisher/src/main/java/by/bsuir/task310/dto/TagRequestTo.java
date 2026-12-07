package by.bsuir.task310.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TagRequestTo(
        Long id,
        @NotNull @Size(min = 2, max = 32) String name) {
}
