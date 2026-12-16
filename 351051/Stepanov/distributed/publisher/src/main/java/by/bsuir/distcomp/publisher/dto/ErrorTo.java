package by.bsuir.distcomp.publisher.dto;

/** Единый формат ответа об ошибке. */
public record ErrorTo(int errorCode, String errorMessage) {
}
