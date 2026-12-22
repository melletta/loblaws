package com.loblaws.assessment.exception;

/**
 * Thrown when a request parameter is invalid, e.g. a blank author or a page below 1.
 */
public class InvalidRequestException extends RuntimeException {

    public InvalidRequestException(String message) {
        super(message);
    }
}
