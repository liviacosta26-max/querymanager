package com.vmetrix.querymanager.exception;

/**
 * Thrown when a referenced entity or field does not exist in metadata.
 * Results in a 404 Not Found.
 */
public class MetadataNotFoundException extends RuntimeException {

    public MetadataNotFoundException(String message) {
        super(message);
    }
}
