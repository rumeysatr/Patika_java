package com.patika.jobfinder.exception;

/**
 * Thrown when a unique business key (username, e-mail, application pair) is already in use.
 */
public class DuplicateResourceException extends BusinessException {

    public DuplicateResourceException(String message) {
        super(ErrorCode.DUPLICATE, message);
    }
}
