package com.workflowplatform.core.incident.infrastructure.zeebeexport;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportRecordHandler;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.model.ZeebeExportedRecord;

public final class IncidentZeebeExportAdapter implements ZeebeExportRecordHandler {
    @Override
    public String valueType() {
        return "INCIDENT";
    }

    @Override
    public void handle(ZeebeExportedRecord record) {
        // Adapter boundary: map INCIDENT records to incident sync use cases in the next wiring pass.
    }
}
