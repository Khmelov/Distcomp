package by.bsuir.distcomp.discussion.exception;


public class NotFoundException extends RuntimeException {
    public NotFoundException(String entity, Long id) {
        super("%s with id=%s not found".formatted(entity, id));
    }
}
