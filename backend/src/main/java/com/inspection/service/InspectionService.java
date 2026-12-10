package com.inspection.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.inspection.domain.Inspection;
import com.inspection.domain.InspectionItem;
import com.inspection.domain.InspectionStatus;
import com.inspection.domain.ItemCondition;
import com.inspection.domain.Vehicle;
import com.inspection.dto.CreateInspectionRequest;
import com.inspection.dto.InspectionItemRequest;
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

/** Service untuk endpoint inspeksi E2-E6 dan aturan bisnis R1-R6. */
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
        Vehicle vehicle = validator.requireVehicle(request.vehicleId());
        boolean hasKey = request.hasKey();
        List<InspectionItemRequest> items = itemsOrEmpty(request.items());
        validator.failIfInvalid(validator.validateItems(vehicle.type, hasKey, items, InspectionStatus.DRAFT));

        Instant now = Instant.now();
        Inspection inspection = new Inspection();
        inspection.vehicleId = vehicle.id;
        inspection.inspectorName = request.inspectorName().trim();
        inspection.hasKey = hasKey;
        inspection.status = InspectionStatus.DRAFT;
        inspection.version = 1;
        inspection.createdAt = now;
        inspection.updatedAt = now;
        inspectionRepository.persist(inspection);

        List<InspectionItem> savedItems = replaceItems(inspection.id, items);
        return InspectionMapper.toDetail(inspection, savedItems);
    }

    /** E3: ganti seluruh items; hanya DRAFT/RECHECK; version wajib dan harus sama. */
    @Transactional
    public InspectionResponse update(Long id, UpdateInspectionRequest request) {
        Inspection inspection = requireInspection(id);
        if (inspection.status != InspectionStatus.DRAFT && inspection.status != InspectionStatus.RECHECK) {
            throw ApiException.conflict("Inspection cannot be updated", "status",
                    inspection.status + " inspection cannot be updated");
        }
        if (request.version() != inspection.version) {
            throw ApiException.conflict("Version conflict", "version", "Version is stale");
        }

        Vehicle vehicle = validator.requireVehicle(inspection.vehicleId);
        boolean hasKey = request.hasKey();
        List<InspectionItemRequest> items = itemsOrEmpty(request.items());
        validator.failIfInvalid(validator.validateItems(vehicle.type, hasKey, items, inspection.status));

        inspection.inspectorName = request.inspectorName().trim();
        inspection.hasKey = hasKey;
        inspection.version++;
        inspection.touch();
        List<InspectionItem> savedItems = replaceItems(inspection.id, items);
        return InspectionMapper.toDetail(inspection, savedItems);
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
        String query = "";
        Map<String, Object> parameters = new java.util.HashMap<>();
        if (status != null) {
            query = "status = :status";
            parameters.put("status", status);
        }
        if (vehicleId != null) {
            query += query.isEmpty() ? "vehicleId = :vehicleId" : " and vehicleId = :vehicleId";
            parameters.put("vehicleId", vehicleId);
        }
        var result = inspectionRepository.find(query + " order by updatedAt desc, id desc", parameters);
        long total = result.count();
        List<InspectionSummaryResponse> items = result.page(io.quarkus.panache.common.Page.of(page - 1, limit)).list().stream()
                .map(InspectionMapper::toSummary)
                .toList();
        return new com.inspection.dto.Page<>(items, new PageMeta(page, limit, total));
    }

    /** E6: pindah status sesuai R4; nilai to tidak dikenal ditolak di resource (400). */
    @Transactional
    public InspectionResponse transition(Long id, InspectionStatus target, String actor, String note) {
        Inspection inspection = requireInspection(id);
        if (!isAllowedTransition(inspection.status, target)) {
            throw ApiException.conflict("Illegal transition", "to",
                    inspection.status + " cannot move to " + target);
        }

        List<InspectionItem> items = itemRepository.findByInspection(id);
        if (target == InspectionStatus.SUBMITTED) {
            Vehicle vehicle = validator.requireVehicle(inspection.vehicleId);
            validator.failIfInvalid(validator.validateItems(vehicle.type, inspection.hasKey,
                    items.stream().map(this::toRequest).toList(), target));
        }
        inspection.status = target;
        inspection.version++;
        inspection.touch();
        return InspectionMapper.toDetail(inspection, items);
    }

    private Inspection requireInspection(Long id) {
        return inspectionRepository.findByIdOptional(id)
                .orElseThrow(() -> ApiException.notFound("Inspection not found"));
    }

    private List<InspectionItemRequest> itemsOrEmpty(List<InspectionItemRequest> items) {
        return items == null ? List.of() : items;
    }

    private List<InspectionItem> replaceItems(Long inspectionId, List<InspectionItemRequest> requests) {
        itemRepository.deleteByInspection(inspectionId);
        List<InspectionItem> items = new ArrayList<>();
        for (InspectionItemRequest request : requests) {
            InspectionItem item = new InspectionItem();
            item.inspectionId = inspectionId;
            item.pointCode = request.pointCode();
            item.condition = ItemCondition.parse(request.condition()).orElseThrow();
            item.note = request.note();
            item.photoRefs = List.copyOf(request.photoRefsOrEmpty());
            itemRepository.persist(item);
            items.add(item);
        }
        return items;
    }

    private InspectionItemRequest toRequest(InspectionItem item) {
        return new InspectionItemRequest(item.pointCode, item.condition.name(), item.note, item.photoRefs);
    }

    private boolean isAllowedTransition(InspectionStatus from, InspectionStatus to) {
        return (from == InspectionStatus.DRAFT && to == InspectionStatus.SUBMITTED)
                || (from == InspectionStatus.SUBMITTED && to == InspectionStatus.APPROVED)
                || (from == InspectionStatus.SUBMITTED && to == InspectionStatus.RECHECK)
                || (from == InspectionStatus.RECHECK && to == InspectionStatus.SUBMITTED);
    }
}
