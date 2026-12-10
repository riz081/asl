package com.inspection.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

/** Envelope standar: sukses memuat data (+meta), gagal memuat errors[]. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(
        boolean success,
        String message,
        T data,
        PageMeta meta,
        List<ApiError> errors) {

    public static <T> ApiResponse<T> ok(String message, T data) {
        return new ApiResponse<>(true, message, data, null, null);
    }

    public static <T> ApiResponse<T> ok(String message, T data, PageMeta meta) {
        return new ApiResponse<>(true, message, data, meta, null);
    }

    public static ApiResponse<Void> failed(String message, List<ApiError> errors) {
        return new ApiResponse<>(false, message, null, null, errors);
    }
}