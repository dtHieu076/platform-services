package com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.policy;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.model.ZeebeExportedRecord;

public final class ZeebeExportRecordTypePolicy {
    public boolean processable(ZeebeExportedRecord record) {
        return record != null && record.recordType() != null && !record.recordType().commandLike();
    }
}
