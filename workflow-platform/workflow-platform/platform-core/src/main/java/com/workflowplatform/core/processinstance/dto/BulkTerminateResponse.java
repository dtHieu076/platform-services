package com.workflowplatform.core.processinstance.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * US-015 extended. mode='sync' → affectedCount available immediately;
 * mode='async' → poll /background-jobs/{backgroundJobId} for the final result.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BulkTerminateResponse {
    private String mode; // "sync" | "async"
    private Integer matchedCount; // instances matching the filter (after scope filtering)
    private Integer affectedCount; // count successfully terminated in sync mode (null for async)
    private UUID backgroundJobId; // async only
}