package com.inspection.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record VehicleResponse(
        Long id,
        @JsonProperty("plate_number") String plateNumber,
        String type,
        String brand,
        String model,
        Integer year) {
}