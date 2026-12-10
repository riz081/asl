package com.inspection.repository;

import com.inspection.domain.Inspection;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class InspectionRepository implements PanacheRepository<Inspection> {
}