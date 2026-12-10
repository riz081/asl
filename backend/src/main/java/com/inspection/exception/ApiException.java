package com.inspection.exception;

import java.util.List;

import com.inspection.dto.ApiError;

/** Exception aplikasi dengan status HTTP dan errors[] yang siap dikirim. */
public class ApiException extends RuntimeException {

    private final int status;
    private final List<ApiError> errors;

    private ApiException(int status, String message, List<ApiError> errors) {
        super(message);
        this.status = status;
        this.errors = List.copyOf(errors);
    }

    public int status() {
        return status;
    }

    public List<ApiError> errors() {
        return errors;
    }

    public static ApiException badRequest(String message, List<ApiError> errors) {
        return new ApiException(400, message, errors);
    }

    public static ApiException badRequest(String message, String field, String reason) {
        return new ApiException(400, message, List.of(new ApiError(field, reason)));
    }

    public static ApiException notFound(String message) {
        return new ApiException(404, message, List.of());
    }

    public static ApiException conflict(String message, String field, String reason) {
        return new ApiException(409, message, List.of(new ApiError(field, reason)));
    }
}