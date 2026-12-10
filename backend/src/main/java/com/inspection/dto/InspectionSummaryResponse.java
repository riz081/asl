package com.inspection.dto;

import java.time.Instant;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Ringkasan untuk list (E5) tanpa items. */
public record InspectionSummaryResponse(
        Long id,
        @JsonProperty("vehicle_id") Long vehicleId,
        @JsonProperty("client_id") UUID clientId,
        @JsonProperty("inspector_name") String inspectorName,
        @JsonProperty("has_key") boolean hasKey,
        String status,
        int version,
        @JsonProperty("created_at") Instant createdAt,
        @JsonProperty("updated_at") Instant updatedAt) {
}