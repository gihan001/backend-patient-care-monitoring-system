package com.pcms.common;

import java.time.Instant;
import java.util.Map;

public record ApiError(
        boolean success,
        int status,
        String error,
        String message,
        String path,
        Instant timestamp,
        Map<String, String> validationErrors
) {
    public static ApiError of(
            int status,
            String error,
            String message,
            String path,
            Map<String, String> validationErrors
    ) {
        return new ApiError(false, status, error, message, path, Instant.now(), validationErrors);
    }
}