package com.inspection.resource;

import java.util.List;

import com.inspection.domain.InspectionStatus;
import com.inspection.dto.ApiResponse;
import com.inspection.dto.CreateInspectionRequest;
import com.inspection.dto.InspectionResponse;
import com.inspection.dto.InspectionSummaryResponse;
import com.inspection.dto.Page;
import com.inspection.dto.TransitionRequest;
import com.inspection.dto.UpdateInspectionRequest;
import com.inspection.exception.ApiException;
import com.inspection.service.InspectionService;
import com.inspection.service.AuditService;
import com.inspection.service.SyncService;
import com.inspection.dto.SyncRequest;
import com.inspection.dto.SyncResponse;

import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/api/v1/inspections")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class InspectionResource {

    private static final int MAX_LIMIT = 100;

    @Inject
    InspectionService inspectionService;

    @Inject
    AuditService auditService;

    @Inject
    SyncService syncService;

    /** E2: buat inspeksi DRAFT. */
    @POST
    public Response create(CreateInspectionRequest request) {
        if (request == null) {
            throw ApiException.badRequest("Validation failed", "body", "Request body is required");
        }
        requireNotBlank(request.inspectorName(), "inspector_name");
        requirePresent(request.hasKey(), "has_key");
        InspectionResponse created = inspectionService.create(request);
        auditService.appendBestEffort(created.id(), "CREATED", null, created.status(), "api", java.util.Map.of());
        return Response.status(Response.Status.CREATED)
                .entity(ApiResponse.ok("Inspection created successfully", created))
                .build();
    }

    /** E3: ubah inspeksi DRAFT/RECHECK, seluruh items diganti. */
    @PUT
    @Path("/{id}")
    public ApiResponse<InspectionResponse> update(@PathParam("id") Long id, UpdateInspectionRequest request) {
        if (request == null) {
            throw ApiException.badRequest("Validation failed", "body", "Request body is required");
        }
        requirePresent(request.version(), "version");
        requireNotBlank(request.inspectorName(), "inspector_name");
        requirePresent(request.hasKey(), "has_key");
        return ApiResponse.ok("Inspection updated successfully", inspectionService.update(id, request));
    }

    /** E4: detail inspeksi beserta items. */
    @GET
    @Path("/{id}")
    public ApiResponse<InspectionResponse> get(@PathParam("id") Long id) {
        return ApiResponse.ok("Inspection retrieved successfully", inspectionService.get(id));
    }

    /** E5: list dengan filter status/vehicle_id dan paginasi. */
    @GET
    public ApiResponse<List<InspectionSummaryResponse>> list(
            @QueryParam("status") String status,
            @QueryParam("vehicle_id") Long vehicleId,
            @QueryParam("page") @DefaultValue("1") int page,
            @QueryParam("limit") @DefaultValue("10") int limit) {
        if (page < 1) {
            throw ApiException.badRequest("Validation failed", "page", "page must be at least 1");
        }
        if (limit < 1 || limit > MAX_LIMIT) {
            throw ApiException.badRequest("Validation failed", "limit", "limit must be between 1 and " + MAX_LIMIT);
        }
        Page<InspectionSummaryResponse> result = inspectionService.list(parseStatus(status), vehicleId, page, limit);
        return ApiResponse.ok("Inspections retrieved successfully", result.items(), result.meta());
    }

    /** E6: pindah status. */
    @POST
    @Path("/{id}/transition")
    public ApiResponse<InspectionResponse> transition(@PathParam("id") Long id, TransitionRequest request) {
        if (request == null) {
            throw ApiException.badRequest("Validation failed", "body", "Request body is required");
        }
        InspectionStatus target = InspectionStatus.parse(request.to())
                .orElseThrow(() -> ApiException.badRequest("Validation failed", "to", "Unknown status value"));
        requireNotBlank(request.actor(), "actor");
        String fromStatus = inspectionService.get(id).status();
        InspectionResponse transitioned = inspectionService.transition(id, target, request.actor(), request.note());
        java.util.Map<String, Object> meta = request.note() == null || request.note().isBlank()
                ? java.util.Map.of()
                : java.util.Map.of("note", request.note());
        auditService.appendBestEffort(transitioned.id(), "STATUS_CHANGED", fromStatus, transitioned.status(), request.actor(), meta);
        return ApiResponse.ok("Inspection transitioned successfully",
                transitioned);
    }

    /** E7: sinkronisasi batch offline; setiap item diproses mandiri. */
    @POST
    @Path("/sync")
    public ApiResponse<SyncResponse> sync(SyncRequest request) {
        if (request == null || request.inspections() == null) {
            throw ApiException.badRequest("Validation failed", "inspections", "inspections array is required");
        }
        return ApiResponse.ok("Inspections synchronized successfully", syncService.sync(request));
    }

    private static InspectionStatus parseStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        try {
            return InspectionStatus.valueOf(status);
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("Validation failed", "status", "Unknown status value");
        }
    }

    private static void requireNotBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw ApiException.badRequest("Validation failed", field, field + " is required");
        }
    }

    private static void requirePresent(Object value, String field) {
        if (value == null) {
            throw ApiException.badRequest("Validation failed", field, field + " is required");
        }
    }
}
