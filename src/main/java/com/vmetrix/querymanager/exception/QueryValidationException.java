package com.vmetrix.querymanager.exception;

/**
 * Thrown when a query request fails semantic validation (unknown entity, invalid comparator, etc.).
 * Results in a 400 Bad Request.
 */
public class QueryValidationException extends RuntimeException {

    public QueryValidationException(String message) {
        super(message);
    }

    public QueryValidationException(String message, Throwable cause) {
        super(message, cause);
    }
}
