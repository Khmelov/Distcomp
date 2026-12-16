package by.burdo.distcomp.publisher.exception;

public class DiscussionTimeoutException extends ApiException {

    public DiscussionTimeoutException() {
        super(ErrorCode.GATEWAY_TIMEOUT, "Discussion service did not respond in time");
    }
}
