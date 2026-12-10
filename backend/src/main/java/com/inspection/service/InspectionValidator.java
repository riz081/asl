package com.inspection.service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.inspection.domain.Checklist;
import com.inspection.domain.InspectionStatus;
import com.inspection.domain.Vehicle;
import com.inspection.dto.ApiError;
import com.inspection.dto.InspectionItemRequest;
import com.inspection.exception.ApiException;
import com.inspection.repository.VehicleRepository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

/**
 * KERANGKA aturan bisnis R1-R5 (R2/R3 sudah ada TODO eksplisit untuk diisi).
 * Kontrak: R1 point_code/condition/vehicle_id valid, R2 ENGINE tanpa kunci,
 * R3 note/foto wajib, R5 14 titik lengkap saat SUBMITTED.
 */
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

        for (InspectionItemRequest item : items) {
            String field = "items." + item.pointCode();

            // TODO(R1): pastikan point_code ada di checklist untuk vehicleType
            //           (checklist.pointsFor(vehicleType)); selain itu tambahkan
            //           errors.add(new ApiError("items." + item.pointCode(), "Unknown point_code"))
            //           dan lanjut ke item berikutnya.
            // TODO(R1): condition wajib diisi (null -> error "condition is required").
            // TODO(R1): point_code duplikat dalam satu request -> error.
            // TODO(R2): bila hasKey == false dan checklist menandai point ini section ENGINE,
            //           condition wajib NOT_INSPECTABLE.
            // TODO(R3): NOT_INSPECTABLE wajib note non-blank;
            //           MAJOR_DAMAGE wajib photo_refs minimal satu.

            sentCodes.add(item.pointCode());
        }

        // TODO(R5): bila targetStatus == SUBMITTED, setiap titik checklist untuk vehicleType
        //           wajib ada di sentCodes; untuk tiap titik yang kurang tambahkan
        //           errors.add(new ApiError("items." + point.pointCode(), "Point is required for SUBMITTED")).

        return errors;
    }

    public void failIfInvalid(List<ApiError> errors) {
        if (!errors.isEmpty()) {
            throw ApiException.badRequest("Validation failed", errors);
        }
    }
}