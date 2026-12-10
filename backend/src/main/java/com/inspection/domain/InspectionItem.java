package com.inspection.domain;

import java.util.ArrayList;
import java.util.List;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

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
@Table(name = "inspection_items")
public class InspectionItem extends PanacheEntityBase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "inspection_id", nullable = false)
    public Long inspectionId;

    @Column(name = "point_code", nullable = false)
    public String pointCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    public ItemCondition condition;

    @Column
    public String note;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "photo_refs", nullable = false)
    public List<String> photoRefs = new ArrayList<>();
}