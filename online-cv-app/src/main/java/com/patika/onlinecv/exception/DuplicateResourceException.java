package com.patika.onlinecv.exception;

/**
 * Thrown when a unique business key (username, e-mail) is already in use.
 */
public class DuplicateResourceException extends BusinessException {

    public DuplicateResourceException(String message) {
        super(ErrorCode.DUPLICATE, message);
    }
}
