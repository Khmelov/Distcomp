package by.burdo.distcomp.discussion.kafka;

import by.burdo.distcomp.discussion.exception.ApiException;
import by.burdo.distcomp.discussion.exception.ConstraintViolations;
import by.burdo.distcomp.discussion.exception.ErrorCode;
import by.burdo.distcomp.discussion.service.PostService;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Executes a command from InTopic and turns the result or the error into a reply for OutTopic.
 */
@Component
public class PostCommandHandler {

    private final PostService postService;

    public PostCommandHandler(PostService postService) {
        this.postService = postService;
    }

    public PostReply handle(PostCommand command) {
        try {
            return execute(command);
        } catch (ApiException exception) {
            return PostReply.error(exception.getErrorCode(), exception.getMessage());
        } catch (ConstraintViolationException exception) {
            return PostReply.error(ErrorCode.VALIDATION_FAILED, ConstraintViolations.describe(exception));
        } catch (RuntimeException exception) {
            return PostReply.error(ErrorCode.INTERNAL_ERROR, "Internal server error");
        }
    }

    private PostReply execute(PostCommand command) {
        return switch (command.operation()) {
            case CREATE -> PostReply.of(HttpStatus.CREATED, postService.create(command.id(), command.toRequest()));
            case UPDATE -> PostReply.of(HttpStatus.OK, postService.update(command.id(), command.toRequest()));
            case FIND_BY_ID -> PostReply.of(HttpStatus.OK, postService.findById(command.id()));
            case FIND_ALL -> PostReply.of(HttpStatus.OK, postService.findAll());
            case FIND_BY_NEWS -> PostReply.of(HttpStatus.OK, postService.findByNewsId(command.newsId()));
            case DELETE -> {
                postService.delete(command.id());
                yield PostReply.noContent();
            }
            case DELETE_BY_NEWS -> {
                postService.deleteByNewsId(command.newsId());
                yield PostReply.noContent();
            }
        };
    }
}
