package by.bsuir.discussion.exception;

import org.springframework.http.HttpStatusCode;

public class ApiException extends RuntimeException {
    private final int code;

    public ApiException(int code, String message) {
        super(message);
        this.code = code;
    }

    public int code() {
        return code;
    }

    public HttpStatusCode status() {
        return HttpStatusCode.valueOf(code / 100);
    }
}
