package com.inspection.service;

import java.util.List;

import com.inspection.dto.InspectionItemResponse;
import com.inspection.dto.InspectionResponse;
import com.inspection.dto.InspectionSummaryResponse;
import com.inspection.domain.Inspection;
import com.inspection.domain.InspectionItem;

/** Konversi entity ke DTO; dipisah agar tidak tercampur dengan aturan bisnis. */
public final class InspectionMapper {

    private InspectionMapper() {
    }

    public static InspectionItemResponse toItemResponse(InspectionItem item) {
        return new InspectionItemResponse(item.pointCode, item.condition.name(), item.note,
                List.copyOf(item.photoRefs));
    }

    public static InspectionResponse toDetail(Inspection inspection, java.util.List<InspectionItem> items) {
        return new InspectionResponse(
                inspection.id,
                inspection.vehicleId,
                inspection.clientId,
                inspection.inspectorName,
                inspection.hasKey,
                inspection.status.name(),
                inspection.version,
                inspection.createdAt,
                inspection.updatedAt,
                items.stream().map(InspectionMapper::toItemResponse).toList());
    }

    public static InspectionSummaryResponse toSummary(Inspection inspection) {
        return new InspectionSummaryResponse(
                inspection.id,
                inspection.vehicleId,
                inspection.clientId,
                inspection.inspectorName,
                inspection.hasKey,
                inspection.status.name(),
                inspection.version,
                inspection.createdAt,
                inspection.updatedAt);
    }
}