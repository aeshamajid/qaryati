package com.qaryati.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Single error format returned by every API endpoint.
 * fieldErrors is filled only for request validation errors.
 */
public record ErrorResponse(
        LocalDateTime timestamp,
        int status,
        String error,
        String message,
        String path,
        List<FieldError> fieldErrors
) {

    public record FieldError(String field, String message) {
    }

    public static ErrorResponse of(HttpStatusCode status, String message, String path,
                                   List<FieldError> fieldErrors) {
        HttpStatus resolved = HttpStatus.resolve(status.value());
        String error = (resolved != null) ? resolved.getReasonPhrase() : "Error";
        return new ErrorResponse(LocalDateTime.now(), status.value(), error, message, path, fieldErrors);
    }
}