package com.inspection.dto;

/** Satu error field-level sesuai kontrak 2.4: { "field": "...", "reason": "..." }. */
public record ApiError(String field, String reason) {
}