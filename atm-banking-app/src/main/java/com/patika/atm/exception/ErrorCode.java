package com.patika.atm.exception;

/**
 * Machine-readable business error codes. Used by both MVC flash messages and the REST API.
 */
public enum ErrorCode {

    VALIDATION,
    NOT_FOUND,
    DUPLICATE,
    INSUFFICIENT_FUNDS,
    ACCOUNT_BLOCKED,
    INVALID_TRANSFER,
    UNAUTHORIZED,
    EXPORT_FAILED
}
