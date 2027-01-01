package com.patika.hr.web.api;

import java.time.LocalDateTime;

public record ApiError(
        String error,
        String message,
        String path,
        LocalDateTime timestamp
) {
}
