package com.patika.onlinecv.web.exception;

import java.time.LocalDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.patika.onlinecv.exception.BusinessException;
import com.patika.onlinecv.exception.ErrorCode;
import com.patika.onlinecv.web.api.ApiError;

import jakarta.servlet.http.HttpServletRequest;

@RestControllerAdvice(basePackages = "com.patika.onlinecv.web.api")
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiError> handleBusiness(BusinessException ex, HttpServletRequest request) {
        HttpStatus status = switch (ex.getCode()) {
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case UNAUTHORIZED -> HttpStatus.FORBIDDEN;
            default -> HttpStatus.BAD_REQUEST;
        };
        ApiError body = new ApiError(ex.getCode().name(), ex.getMessage(), request.getRequestURI(), LocalDateTime.now());
        return ResponseEntity.status(status).body(body);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleUnexpected(Exception ex, HttpServletRequest request) {
        log.error("Unhandled API error on {}: {}", request.getRequestURI(), ex.getMessage(), ex);
        ApiError body = new ApiError(ErrorCode.VALIDATION.name(), "Beklenmeyen bir sunucu hatası oluştu.",
                request.getRequestURI(), LocalDateTime.now());
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body);
    }
}
