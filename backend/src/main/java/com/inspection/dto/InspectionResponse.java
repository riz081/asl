package com.inspection.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Detail inspeksi (E4) beserta items. */
public record InspectionResponse(
        Long id,
        @JsonProperty("vehicle_id") Long vehicleId,
        @JsonProperty("client_id") UUID clientId,
        @JsonProperty("inspector_name") String inspectorName,
        @JsonProperty("has_key") boolean hasKey,
        String status,
        int version,
        @JsonProperty("created_at") Instant createdAt,
        @JsonProperty("updated_at") Instant updatedAt,
        List<InspectionItemResponse> items) {
}