package com.inspection.service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import com.inspection.domain.Inspection;
import com.inspection.domain.InspectionItem;
import com.inspection.domain.InspectionStatus;
import com.inspection.domain.ItemCondition;
import com.inspection.domain.Vehicle;
import com.inspection.dto.ApiError;
import com.inspection.dto.InspectionItemRequest;
import com.inspection.dto.SyncInspectionRequest;
import com.inspection.dto.SyncResult;
import com.inspection.repository.InspectionItemRepository;
import com.inspection.repository.InspectionRepository;
import com.inspection.repository.VehicleRepository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.transaction.Transactional.TxType;

/**
 * Worker E7. REQUIRES_NEW memastikan satu item batch punya transaksi PostgreSQL sendiri.
 * Audit sengaja dilakukan caller setelah method ini return dan transaksinya sudah commit.
 */
@ApplicationScoped
public class SyncItemService {

    @Inject
    InspectionRepository inspectionRepository;

    @Inject
    InspectionItemRepository itemRepository;

    @Inject
    VehicleRepository vehicleRepository;

    @Inject
    InspectionValidator validator;

    @Transactional(TxType.REQUIRES_NEW)
    public SyncProcessingResult process(SyncInspectionRequest request) {
        UUID clientId = parseClientId(request.clientId());
        if (clientId == null) {
            return rejected(request.clientId(), "client_id", "client_id must be a UUID");
        }

        InspectionStatus requestedStatus = parseSyncStatus(request.status());
        if (requestedStatus == null) {
            return rejected(request.clientId(), "status", "status must be DRAFT or SUBMITTED");
        }
        if (request.inspectorName() == null || request.inspectorName().isBlank()) {
            return rejected(request.clientId(), "inspector_name", "inspector_name is required");
        }
        if (request.hasKey() == null) {
            return rejected(request.clientId(), "has_key", "has_key is required");
        }

        Inspection existing = inspectionRepository.find("clientId", clientId).firstResult();
        if (existing == null) {
            return create(request, clientId, requestedStatus);
        }
        return updateOrResolve(request, existing, requestedStatus);
    }

    private SyncProcessingResult create(SyncInspectionRequest request, UUID clientId, InspectionStatus requestedStatus) {
        Vehicle vehicle = vehicleRepository.findByIdOptional(request.vehicleId()).orElse(null);
        if (vehicle == null) {
            return rejected(request.clientId(), "vehicle_id", "Vehicle not found");
        }
        List<InspectionItemRequest> items = itemsOrEmpty(request.items());
        List<ApiError> errors = validator.validateItems(vehicle.type, request.hasKey(), items, requestedStatus);
        if (!errors.isEmpty()) {
            return new SyncProcessingResult(SyncResult.rejected(request.clientId(), errors), null, null);
        }

        Instant now = Instant.now();
        Inspection inspection = new Inspection();
        inspection.clientId = clientId;
        inspection.vehicleId = vehicle.id;
        inspection.inspectorName = request.inspectorName().trim();
        inspection.hasKey = request.hasKey();
        inspection.status = requestedStatus;
        inspection.version = 1;
        inspection.createdAt = now;
        inspection.updatedAt = now;
        inspectionRepository.persist(inspection);
        persistItems(inspection.id, items);

        return new SyncProcessingResult(
                new SyncResult(request.clientId(), "CREATED", inspection.id, 1, null, List.of()),
                null, requestedStatus.name());
    }

    private SyncProcessingResult updateOrResolve(SyncInspectionRequest request, Inspection existing,
            InspectionStatus requestedStatus) {
        List<InspectionItem> currentItems = itemRepository.findByInspection(existing.id);
        if (isIdentical(request, existing, currentItems, requestedStatus)) {
            return new SyncProcessingResult(new SyncResult(request.clientId(), "DUPLICATE", existing.id,
                    existing.version, null, List.of()), null, null);
        }
        if (existing.status == InspectionStatus.APPROVED || existing.status == InspectionStatus.SUBMITTED
                || request.baseVersion() == null || request.baseVersion() != existing.version) {
            return new SyncProcessingResult(new SyncResult(request.clientId(), "CONFLICT", existing.id,
                    existing.version, existing.status.name(), List.of()), existing.status.name(), existing.status.name());
        }

        Vehicle vehicle = vehicleRepository.findByIdOptional(request.vehicleId()).orElse(null);
        if (vehicle == null) {
            return rejected(request.clientId(), "vehicle_id", "Vehicle not found");
        }
        List<InspectionItemRequest> items = itemsOrEmpty(request.items());
        List<ApiError> errors = validator.validateItems(vehicle.type, request.hasKey(), items, requestedStatus);
        if (!errors.isEmpty()) {
            return new SyncProcessingResult(SyncResult.rejected(request.clientId(), errors), existing.status.name(), null);
        }

        InspectionStatus previousStatus = existing.status;
        existing.vehicleId = vehicle.id;
        existing.inspectorName = request.inspectorName().trim();
        existing.hasKey = request.hasKey();
        existing.status = requestedStatus;
        existing.version++;
        existing.touch();
        itemRepository.deleteByInspection(existing.id);
        persistItems(existing.id, items);

        return new SyncProcessingResult(new SyncResult(request.clientId(), "UPDATED", existing.id,
                existing.version, null, List.of()), previousStatus.name(), requestedStatus.name());
    }

    private boolean isIdentical(SyncInspectionRequest request, Inspection inspection,
            List<InspectionItem> storedItems, InspectionStatus requestedStatus) {
        if (!inspection.vehicleId.equals(request.vehicleId())
                || !inspection.inspectorName.equals(request.inspectorName())
                || inspection.hasKey != request.hasKey()
                || inspection.status != requestedStatus) {
            return false;
        }
        return canonicalIncoming(itemsOrEmpty(request.items())).equals(canonicalStored(storedItems));
    }

    private List<String> canonicalIncoming(List<InspectionItemRequest> items) {
        return items.stream().map(item -> canonical(item.pointCode(), item.condition(), item.note(), item.photoRefsOrEmpty()))
                .sorted().toList();
    }

    private List<String> canonicalStored(List<InspectionItem> items) {
        return items.stream().map(item -> canonical(item.pointCode, item.condition.name(), item.note, item.photoRefs))
                .sorted().toList();
    }

    private String canonical(String pointCode, String condition, String note, List<String> photoRefs) {
        List<String> sortedPhotos = photoRefs.stream().sorted(Comparator.naturalOrder()).toList();
        return String.join("\u001F", String.valueOf(pointCode), String.valueOf(condition),
                String.valueOf(note), String.join("\u001E", sortedPhotos));
    }

    private void persistItems(Long inspectionId, List<InspectionItemRequest> requests) {
        for (InspectionItemRequest request : requests) {
            InspectionItem item = new InspectionItem();
            item.inspectionId = inspectionId;
            item.pointCode = request.pointCode();
            item.condition = ItemCondition.parse(request.condition()).orElseThrow();
            item.note = request.note();
            item.photoRefs = List.copyOf(request.photoRefsOrEmpty());
            itemRepository.persist(item);
        }
    }

    private SyncProcessingResult rejected(String clientId, String field, String reason) {
        return new SyncProcessingResult(SyncResult.rejected(clientId, List.of(new ApiError(field, reason))), null, null);
    }

    private UUID parseClientId(String clientId) {
        try {
            return UUID.fromString(clientId);
        } catch (RuntimeException exception) {
            return null;
        }
    }

    private InspectionStatus parseSyncStatus(String value) {
        return InspectionStatus.parse(value)
                .filter(status -> status == InspectionStatus.DRAFT || status == InspectionStatus.SUBMITTED)
                .orElse(null);
    }

    private List<InspectionItemRequest> itemsOrEmpty(List<InspectionItemRequest> items) {
        return items == null ? List.of() : items;
    }
}
