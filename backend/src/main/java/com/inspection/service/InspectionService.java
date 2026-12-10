package com.inspection.service;

import java.util.List;

import com.inspection.domain.Inspection;
import com.inspection.domain.InspectionItem;
import com.inspection.domain.InspectionStatus;
import com.inspection.domain.Vehicle;
import com.inspection.dto.ApiError;
import com.inspection.dto.CreateInspectionRequest;
import com.inspection.dto.InspectionResponse;
import com.inspection.dto.InspectionSummaryResponse;
import com.inspection.dto.Page;
import com.inspection.dto.PageMeta;
import com.inspection.dto.UpdateInspectionRequest;
import com.inspection.exception.ApiException;
import com.inspection.repository.InspectionItemRepository;
import com.inspection.repository.InspectionRepository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

/**
 * KERANGKA service inspeksi. E2/E3/E5/E6 berisi TODO untuk logika inti
 * (validasi, state machine R4, optimistic locking R6, paginasi E5).
 */
@ApplicationScoped
public class InspectionService {

    @Inject
    InspectionRepository inspectionRepository;

    @Inject
    InspectionItemRepository itemRepository;

    @Inject
    InspectionValidator validator;

    /** E2: buat inspeksi DRAFT; items opsional. */
    @Transactional
    public InspectionResponse create(CreateInspectionRequest request) {
        // TODO(E2): Vehicle vehicle = validator.requireVehicle(request.vehicleId());
        // TODO(E2): List<ApiError> errors = validator.validateItems(vehicle.type, hasKey, items, DRAFT);
        //           lalu validator.failIfInvalid(errors).
        // TODO(E2): simpan Inspection (status DRAFT, version 1, createdAt/updatedAt = now)
        //           lalu simpan seluruh items. Audit CREATED dicatat pada Fase 2.
        throw new UnsupportedOperationException("TODO E2: implementasi create inspection");
    }

    /** E3: ganti seluruh items; hanya DRAFT/RECHECK; version wajib dan harus sama. */
    @Transactional
    public InspectionResponse update(Long id, UpdateInspectionRequest request) {
        // TODO(E3/R6): ambil inspeksi (404 bila tidak ada).
        // TODO(R6): status selain DRAFT/RECHECK -> 409.
        // TODO(R6): request.version != inspection.version -> 409 (version basi).
        // TODO(E3): validasi items (R1-R5 dengan target status = status saat ini),
        //           hapus items lama, simpan items baru, version += 1, touch().
        throw new UnsupportedOperationException("TODO E3: implementasi update inspection");
    }

    /** E4: detail + items, urut point_code agar stabil. */
    @Transactional
    public InspectionResponse get(Long id) {
        Inspection inspection = inspectionRepository.findByIdOptional(id)
                .orElseThrow(() -> ApiException.notFound("Inspection not found"));
        return InspectionMapper.toDetail(inspection, itemRepository.findByInspection(id));
    }

    /** E5: filter status/vehicle_id, sort updated_at DESC + id DESC, meta page/limit/total. */
    @Transactional
    public Page<InspectionSummaryResponse> list(InspectionStatus status, Long vehicleId, int page, int limit) {
        // TODO(E5): bangun query dinamis:
        //   - WHERE status = :status bila status != null
        //   - AND vehicle_id = :vehicleId bila vehicleId != null
        //   - ORDER BY updated_at DESC, id DESC (tie-break agar paginasi stabil)
        //   - offset = (page - 1) * limit; count() untuk meta.total
        //   - map hasil dengan InspectionMapper.toSummary dan bungkus PageMeta(page, limit, total)
        throw new UnsupportedOperationException("TODO E5: implementasi list + paginasi");
    }

    /** E6: pindah status sesuai R4; nilai to tidak dikenal ditolak di resource (400). */
    @Transactional
    public InspectionResponse transition(Long id, InspectionStatus target, String actor, String note) {
        // TODO(E6/R4): ambil inspeksi (404).
        // TODO(R4): transisi sah hanya DRAFT->SUBMITTED, SUBMITTED->APPROVED,
        //           SUBMITTED->RECHECK, RECHECK->SUBMITTED; selain itu 409.
        // TODO(R5): transisi ke SUBMITTED wajib memvalidasi 14 titik terisi.
        // TODO(E6): version += 1, touch(); audit transisi dicatat pada Fase 2.
        throw new UnsupportedOperationException("TODO E6: implementasi transisi status");
    }
}