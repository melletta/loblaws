package com.loblaws.assessment.exception;

/**
 * Thrown when a call to the backend API fails: an error status, an unreachable host,
 * a timeout, or a response body that cannot be read.
 */
public class BackendApiException extends RuntimeException {

    private final boolean timeout;

    public BackendApiException(String message, Throwable cause, boolean timeout) {
        super(message, cause);
        this.timeout = timeout;
    }

    public boolean isTimeout() {
        return timeout;
    }
}
