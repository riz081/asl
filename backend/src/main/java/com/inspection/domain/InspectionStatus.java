package com.inspection.domain;

import java.util.Optional;

/** Status inspeksi sesuai kontrak Bagian 1.2. */
public enum InspectionStatus {
    DRAFT,
    SUBMITTED,
    APPROVED,
    RECHECK;

    public static Optional<InspectionStatus> parse(String value) {
        if (value == null) {
            return Optional.empty();
        }
        for (InspectionStatus status : values()) {
            if (status.name().equals(value)) {
                return Optional.of(status);
            }
        }
        return Optional.empty();
    }
}