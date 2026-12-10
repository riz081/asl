package com.inspection.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

public record InspectionItemResponse(
        @JsonProperty("point_code") String pointCode,
        String condition,
        String note,
        @JsonProperty("photo_refs") List<String> photoRefs) {
}