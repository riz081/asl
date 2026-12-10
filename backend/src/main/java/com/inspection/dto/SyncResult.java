package com.inspection.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/** Hasil satu item E7, selalu mempertahankan urutan payload. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record SyncResult(
        @JsonProperty("client_id") String clientId,
        String result,
        @JsonProperty("inspection_id") Long inspectionId,
        @JsonProperty("server_version") Integer serverVersion,
        @JsonProperty("server_status") String serverStatus,
        List<ApiError> errors) {

    public static SyncResult rejected(String clientId, List<ApiError> errors) {
        return new SyncResult(clientId, "REJECTED", null, null, null, errors);
    }
}
