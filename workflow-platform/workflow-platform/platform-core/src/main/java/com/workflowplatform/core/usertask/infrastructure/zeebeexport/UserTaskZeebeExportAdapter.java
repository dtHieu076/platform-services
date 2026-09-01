package com.workflowplatform.core.usertask.infrastructure.zeebeexport;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportRecordHandler;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.model.ZeebeExportedRecord;

public final class UserTaskZeebeExportAdapter implements ZeebeExportRecordHandler {
    @Override
    public String valueType() {
        return "USER_TASK";
    }

    @Override
    public void handle(ZeebeExportedRecord record) {
        // Adapter boundary: map USER_TASK records to usertask sync use cases in the next wiring pass.
    }
}
