package com.inspection.service;

import java.util.List;

import com.inspection.domain.Vehicle;
import com.inspection.dto.VehicleResponse;
import com.inspection.repository.VehicleRepository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class VehicleService {

    @Inject
    VehicleRepository vehicleRepository;

    @Transactional
    public List<VehicleResponse> findAll() {
        return vehicleRepository.listAll().stream().map(VehicleService::toResponse).toList();
    }

    private static VehicleResponse toResponse(Vehicle vehicle) {
        return new VehicleResponse(vehicle.id, vehicle.plateNumber, vehicle.type,
                vehicle.brand, vehicle.model, vehicle.year);
    }
}