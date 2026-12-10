package com.inspection.service;

import com.inspection.dto.SyncResult;

/** Hasil worker per-item beserta data yang dibutuhkan audit setelah commit PostgreSQL. */
record SyncProcessingResult(
        SyncResult response,
        String fromStatus,
        String toStatus) {
}
