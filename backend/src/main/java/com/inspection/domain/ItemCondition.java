package com.inspection.domain;

import java.util.Optional;

/** Nilai condition yang sah untuk satu titik inspeksi. */
public enum ItemCondition {
    GOOD,
    MINOR_DAMAGE,
    MAJOR_DAMAGE,
    NOT_INSPECTABLE;

    public static Optional<ItemCondition> parse(String value) {
        if (value == null) {
            return Optional.empty();
        }
        for (ItemCondition condition : values()) {
            if (condition.name().equals(value)) {
                return Optional.of(condition);
            }
        }
        return Optional.empty();
    }
}