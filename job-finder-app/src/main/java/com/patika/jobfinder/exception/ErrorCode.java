package com.patika.jobfinder.exception;

/**
 * Machine-readable business error codes used by MVC and the REST API.
 */
public enum ErrorCode {

    VALIDATION,
    NOT_FOUND,
    DUPLICATE,
    ACCOUNT_BLOCKED,
    INVALID_POSTING_STATE,
    DUPLICATE_APPLICATION,
    INVALID_APPLICATION_STATE,
    UNAUTHORIZED,
    EXPORT_FAILED
}
