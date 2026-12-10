package com.inspection.resource;

import com.inspection.dto.ApiResponse;
import com.inspection.dto.VehicleResponse;
import com.inspection.service.VehicleService;

import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

@Path("/api/v1/vehicles")
@Produces(MediaType.APPLICATION_JSON)
public class VehicleResource {

    @Inject
    VehicleService vehicleService;

    @GET
    public ApiResponse<java.util.List<VehicleResponse>> list() {
        return ApiResponse.ok("Vehicles retrieved successfully", vehicleService.findAll());
    }
}