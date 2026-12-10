package com.inspection.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

public record CreateInspectionRequest(
        @JsonProperty("vehicle_id") Long vehicleId,
        @JsonProperty("inspector_name") String inspectorName,
        @JsonProperty("has_key") Boolean hasKey,
        List<InspectionItemRequest> items) {
}