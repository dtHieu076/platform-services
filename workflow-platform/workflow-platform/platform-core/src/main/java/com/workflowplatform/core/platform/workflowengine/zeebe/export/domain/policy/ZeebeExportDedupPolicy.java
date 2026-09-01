package com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.policy;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.model.ZeebeExportedRecord;

public final class ZeebeExportDedupPolicy {
    public String dedupKey(ZeebeExportedRecord record) {
        String partition = record.partitionId() == null || record.partitionId().value() == null ? "unknown" : String.valueOf(record.partitionId().value());
        String position = record.position() == null || record.position().value() == null ? "unknown" : String.valueOf(record.position().value());
        String key = record.key() == null || record.key().value() == null ? "unknown" : String.valueOf(record.key().value());
        return partition + ":" + position + ":" + key;
    }
}
