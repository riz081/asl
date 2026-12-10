package com.inspection.dto;

import java.util.List;

/** Hasil list E5: data + meta paginasi. */
public record Page<T>(List<T> items, PageMeta meta) {
}