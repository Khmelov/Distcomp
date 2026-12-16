package by.burdo.distcomp.publisher.exception;

public class DiscussionUnavailableException extends ApiException {

    public DiscussionUnavailableException() {
        super(ErrorCode.SERVICE_UNAVAILABLE, "Discussion service is unavailable");
    }
}
