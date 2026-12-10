package com.inspection.dto;

import java.time.Instant;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Dokumen audit MongoDB yang dipaparkan E8. */
public record AuditLogResponse(
        @JsonProperty("inspection_id") Long inspectionId,
        String action,
        @JsonProperty("from_status") String fromStatus,
        @JsonProperty("to_status") String toStatus,
        String actor,
        Instant at,
        Map<String, Object> meta) {
}
