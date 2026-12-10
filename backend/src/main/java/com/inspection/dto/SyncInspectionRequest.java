package com.inspection.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Satu inspeksi offline pada payload E7. */
public record SyncInspectionRequest(
        @JsonProperty("client_id") String clientId,
        @JsonProperty("base_version") Integer baseVersion,
        @JsonProperty("vehicle_id") Long vehicleId,
        @JsonProperty("inspector_name") String inspectorName,
        @JsonProperty("has_key") Boolean hasKey,
        String status,
        List<InspectionItemRequest> items) {
}
