package com.workflowplatform.core.job.infrastructure.zeebeexport;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportRecordHandler;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.model.ZeebeExportedRecord;

public final class JobZeebeExportAdapter implements ZeebeExportRecordHandler {
    @Override
    public String valueType() {
        return "JOB";
    }

    @Override
    public void handle(ZeebeExportedRecord record) {
        // Adapter boundary: map JOB records to job sync use cases in the next wiring pass.
    }
}
