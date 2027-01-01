package com.patika.hr.exception;

/**
 * Machine-readable business error codes used by MVC and the REST API.
 */
public enum ErrorCode {

    VALIDATION,
    NOT_FOUND,
    DUPLICATE,
    ACCOUNT_BLOCKED,
    INVALID_LEAVE,
    LEAVE_OVERLAP,
    INVALID_LEAVE_STATE,
    UNAUTHORIZED,
    EXPORT_FAILED
}
