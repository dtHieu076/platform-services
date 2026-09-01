package com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.model.ZeebeExportedRecord;

public interface ZeebeExportDeadLetterPort {
    void record(ZeebeExportedRecord record, String reason, Throwable cause);
}
