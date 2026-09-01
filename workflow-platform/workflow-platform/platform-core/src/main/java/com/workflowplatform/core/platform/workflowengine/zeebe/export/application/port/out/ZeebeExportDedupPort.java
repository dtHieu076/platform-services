package com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.model.ZeebeExportedRecord;

public interface ZeebeExportDedupPort {
    boolean alreadyProcessed(ZeebeExportedRecord record);
    void markProcessed(ZeebeExportedRecord record);
}
