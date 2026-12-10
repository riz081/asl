package com.inspection.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import io.quarkus.hibernate.orm.panache.PanacheEntityBase;

@Entity
@Table(name = "vehicles")
public class Vehicle extends PanacheEntityBase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "plate_number", nullable = false, unique = true)
    public String plateNumber;

    @Column(nullable = false)
    public String type;

    @Column(nullable = false)
    public String brand;

    @Column(nullable = false)
    public String model;

    @Column(nullable = false)
    public Integer year;
}