package com.workflowplatform.core.processinstance.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BulkTerminatePreviewResponse {
    private int matchedCount;
    private boolean cappedByMaxLimit; // true khi số lượng bản ghi đạt ngưỡng bảo vệ BULK_MAX_MATCH (10.000)
}