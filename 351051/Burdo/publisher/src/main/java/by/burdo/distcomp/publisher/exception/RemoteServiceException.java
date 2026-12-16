package by.burdo.distcomp.publisher.exception;

import by.burdo.distcomp.publisher.dto.response.ErrorResponseTo;
import org.springframework.http.HttpStatusCode;

public class RemoteServiceException extends RuntimeException {

    private final HttpStatusCode status;
    private final ErrorResponseTo error;

    public RemoteServiceException(HttpStatusCode status, ErrorResponseTo error) {
        super(error.errorMessage());
        this.status = status;
        this.error = error;
    }

    public HttpStatusCode getStatus() {
        return status;
    }

    public ErrorResponseTo getError() {
        return error;
    }
}
