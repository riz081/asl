package com.inspection.resource;

import java.util.List;

import com.inspection.dto.ApiResponse;
import com.inspection.dto.AuditLogResponse;
import com.inspection.exception.ApiException;
import com.inspection.repository.InspectionRepository;
import com.inspection.service.AuditService;

import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

/** E8: audit MongoDB per inspeksi, urut waktu naik. */
@Path("/api/v1/inspections/{id}/audit")
@Produces(MediaType.APPLICATION_JSON)
public class AuditResource {

    @Inject
    InspectionRepository inspectionRepository;

    @Inject
    AuditService auditService;

    @GET
    public ApiResponse<List<AuditLogResponse>> get(@PathParam("id") Long id) {
        if (inspectionRepository.findByIdOptional(id).isEmpty()) {
            throw ApiException.notFound("Inspection not found");
        }
        return ApiResponse.ok("Inspection audit retrieved successfully", auditService.findByInspectionId(id));
    }
}
