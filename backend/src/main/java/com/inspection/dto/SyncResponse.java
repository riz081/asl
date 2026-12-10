package com.inspection.dto;

import java.util.List;

/** Data response E7. */
public record SyncResponse(List<SyncResult> results) {
}
