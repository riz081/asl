package com.inspection.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.inspection.dto.SyncInspectionRequest;
import com.inspection.dto.SyncRequest;
import com.inspection.dto.SyncResponse;
import com.inspection.dto.SyncResult;
import com.inspection.dto.ApiError;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

/** Koordinator batch E7: urutan output sama dengan urutan input. */
@ApplicationScoped
public class SyncService {

    @Inject
    SyncItemService syncItemService;

    @Inject
    AuditService auditService;

    public SyncResponse sync(SyncRequest request) {
        List<SyncResult> results = new ArrayList<>();
        String actor = request.deviceId() == null || request.deviceId().isBlank() ? "unknown-device" : request.deviceId();
        for (SyncInspectionRequest inspection : request.inspections()) {
            if (inspection == null) {
                SyncProcessingResult rejected = new SyncProcessingResult(
                        SyncResult.rejected(null, List.of(new ApiError("inspections", "Item must not be null"))), null, null);
                results.add(rejected.response());
                writeAuditBestEffort(actor, rejected);
                continue;
            }
            SyncProcessingResult processed = syncItemService.process(inspection);
            results.add(processed.response());
            writeAuditBestEffort(actor, processed);
        }
        return new SyncResponse(results);
    }

    private void writeAuditBestEffort(String actor, SyncProcessingResult processed) {
        SyncResult result = processed.response();
        if ("DUPLICATE".equals(result.result())) {
            return;
        }
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("client_id", result.clientId());
        meta.put("result", result.result());
        if (result.serverVersion() != null) {
            meta.put("server_version", result.serverVersion());
        }
        if (result.serverStatus() != null) {
            meta.put("server_status", result.serverStatus());
        }
        if (!result.errors().isEmpty()) {
            meta.put("errors", result.errors().stream()
                    .map(error -> new org.bson.Document("field", error.field()).append("reason", error.reason())).toList());
        }
        auditService.appendBestEffort(result.inspectionId(), result.result(), processed.fromStatus(),
                processed.toStatus(), actor, meta);
    }
}
