package com.inspection.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

/** E3: items[] menggantikan seluruh items lama; version wajib. */
public record UpdateInspectionRequest(
        Integer version,
        @JsonProperty("inspector_name") String inspectorName,
        @JsonProperty("has_key") Boolean hasKey,
        List<InspectionItemRequest> items) {
}