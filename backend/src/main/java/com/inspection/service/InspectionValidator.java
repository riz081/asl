package com.inspection.service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.inspection.domain.Checklist;
import com.inspection.domain.ItemCondition;
import com.inspection.domain.InspectionStatus;
import com.inspection.domain.Vehicle;
import com.inspection.dto.ApiError;
import com.inspection.dto.InspectionItemRequest;
import com.inspection.exception.ApiException;
import com.inspection.repository.VehicleRepository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

/** Aturan bisnis R1-R5 untuk payload inspeksi. */
@ApplicationScoped
public class InspectionValidator {

    @Inject
    Checklist checklist;

    @Inject
    VehicleRepository vehicleRepository;

    /** R1: vehicle_id wajib ada di database; tidak ada -> 404. */
    public Vehicle requireVehicle(Long vehicleId) {
        if (vehicleId == null) {
            throw ApiException.badRequest("Validation failed", "vehicle_id", "vehicle_id is required");
        }
        return vehicleRepository.findByIdOptional(vehicleId)
                .orElseThrow(() -> ApiException.notFound("Vehicle not found"));
    }

    /**
     * Validasi daftar items terhadap R1, R2, R3 dan (bila targetStatus SUBMITTED) R5.
     * Mengembalikan seluruh error sekaligus agar klien bisa memperbaiki dalam satu iterasi.
     */
    public List<ApiError> validateItems(String vehicleType, boolean hasKey,
            List<InspectionItemRequest> items, InspectionStatus targetStatus) {
        List<ApiError> errors = new ArrayList<>();
        Set<String> sentCodes = new HashSet<>();
        Set<String> validCodes = checklist.pointsFor(vehicleType).stream()
                .map(Checklist.Point::pointCode)
                .collect(java.util.stream.Collectors.toSet());

        for (InspectionItemRequest item : items) {
            if (item == null) {
                errors.add(new ApiError("items", "Item must not be null"));
                continue;
            }
            String pointCode = item.pointCode();
            String field = pointCode == null || pointCode.isBlank() ? "items" : "items." + pointCode;
            if (pointCode == null || pointCode.isBlank() || !validCodes.contains(pointCode)) {
                errors.add(new ApiError(field, "Unknown point_code"));
                continue;
            }
            if (!sentCodes.add(pointCode)) {
                errors.add(new ApiError(field, "Duplicate point_code"));
                continue;
            }

            ItemCondition condition = ItemCondition.parse(item.condition()).orElse(null);
            if (condition == null) {
                errors.add(new ApiError(field, "Invalid condition"));
                continue;
            }
            if (!hasKey && checklist.isEnginePoint(pointCode) && condition != ItemCondition.NOT_INSPECTABLE) {
                errors.add(new ApiError(field, "ENGINE point must be NOT_INSPECTABLE when has_key is false"));
            }
            if (condition == ItemCondition.NOT_INSPECTABLE && (item.note() == null || item.note().isBlank())) {
                errors.add(new ApiError(field, "NOT_INSPECTABLE requires note"));
            }
            if (condition == ItemCondition.MAJOR_DAMAGE && item.photoRefsOrEmpty().isEmpty()) {
                errors.add(new ApiError(field, "MAJOR_DAMAGE requires at least one photo_ref"));
            }
        }

        if (targetStatus == InspectionStatus.SUBMITTED) {
            checklist.pointsFor(vehicleType).stream()
                    .filter(point -> !sentCodes.contains(point.pointCode()))
                    .forEach(point -> errors.add(new ApiError("items." + point.pointCode(),
                            "Point is required for SUBMITTED")));
        }

        return errors;
    }

    public void failIfInvalid(List<ApiError> errors) {
        if (!errors.isEmpty()) {
            throw ApiException.badRequest("Validation failed", errors);
        }
    }
}
