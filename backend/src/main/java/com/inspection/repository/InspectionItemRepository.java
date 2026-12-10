package com.inspection.repository;

import java.util.List;

import com.inspection.domain.InspectionItem;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class InspectionItemRepository implements PanacheRepository<InspectionItem> {

    public List<InspectionItem> findByInspection(Long inspectionId) {
        return list("inspectionId = ?1 order by pointCode", inspectionId);
    }

    public void deleteByInspection(Long inspectionId) {
        delete("inspectionId", inspectionId);
    }
}