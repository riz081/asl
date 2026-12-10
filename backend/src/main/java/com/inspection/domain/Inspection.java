package com.inspection.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import io.quarkus.hibernate.orm.panache.PanacheEntityBase;

@Entity
@Table(name = "inspections")
public class Inspection extends PanacheEntityBase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "vehicle_id", nullable = false)
    public Long vehicleId;

    @Column(name = "client_id", unique = true)
    public UUID clientId;

    @Column(name = "inspector_name", nullable = false)
    public String inspectorName;

    @Column(name = "has_key", nullable = false)
    public boolean hasKey;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    public InspectionStatus status;

    @Column(nullable = false)
    public int version;

    @Column(name = "created_at", nullable = false)
    public Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    public Instant updatedAt;

    public void touch() {
        this.updatedAt = Instant.now();
    }
}