package com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.model;

import java.util.List;

public record ZeebeExportedRecordBatch(List<ZeebeExportedRecord> records) {
    public ZeebeExportedRecordBatch {
        records = records == null ? List.of() : List.copyOf(records);
    }
}
