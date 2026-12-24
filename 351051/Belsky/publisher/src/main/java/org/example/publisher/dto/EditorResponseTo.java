package org.example.publisher.dto;

public record EditorResponseTo(
        Long id,
        String login,
        String password,
        String firstname,
        String lastname
) {
}
