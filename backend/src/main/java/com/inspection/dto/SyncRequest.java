package com.inspection.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Batch E7. Array inspections wajib ada; boleh kosong. */
public record SyncRequest(
        @JsonProperty("device_id") String deviceId,
        List<SyncInspectionRequest> inspections) {
}
