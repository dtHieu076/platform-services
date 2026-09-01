package com.workflowplatform.core.processinstance.infrastructure.zeebeexport;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportRecordHandler;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.model.ZeebeExportedRecord;

public final class ProcessInstanceZeebeExportAdapter implements ZeebeExportRecordHandler {
    @Override
    public String valueType() {
        return "PROCESS_INSTANCE";
    }

    @Override
    public void handle(ZeebeExportedRecord record) {
        // Adapter boundary: map PROCESS_INSTANCE records to processinstance sync use cases in the next wiring pass.
    }
}
