package com.patika.jobfinder.exception;

/**
 * Thrown when an entity cannot be found. Maps to HTTP 404 in the REST layer.
 */
public class ResourceNotFoundException extends BusinessException {

    public ResourceNotFoundException(String message) {
        super(ErrorCode.NOT_FOUND, message);
    }
}
