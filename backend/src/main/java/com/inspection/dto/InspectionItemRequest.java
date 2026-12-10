package com.inspection.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

/** condition diterima sebagai String lalu di-parse agar error 400 bisa field-level. */
public record InspectionItemRequest(
        @JsonProperty("point_code") String pointCode,
        String condition,
        String note,
        @JsonProperty("photo_refs") List<String> photoRefs) {

    public List<String> photoRefsOrEmpty() {
        return photoRefs == null ? List.of() : photoRefs;
    }
}