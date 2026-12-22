package com.loblaws.assessment.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Turns backend failures into problem-detail responses. The backend's own error details are
 * logged but not returned to the caller.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(BackendApiException.class)
    public ProblemDetail handleBackendApiException(BackendApiException ex) {
        log.error("Backend API call failed: {}", ex.getMessage(), ex);
        if (ex.isTimeout()) {
            return ProblemDetail.forStatusAndDetail(HttpStatus.GATEWAY_TIMEOUT,
                    "The article backend did not respond in time.");
        }
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY,
                "The article backend is unavailable or returned an invalid response.");
    }
}
