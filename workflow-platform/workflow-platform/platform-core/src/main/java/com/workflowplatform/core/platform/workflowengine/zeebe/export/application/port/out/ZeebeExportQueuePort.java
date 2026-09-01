package com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.model.ZeebeExportedRecord;

public interface ZeebeExportQueuePort {
    void put(ZeebeExportedRecord record) throws InterruptedException;
    ZeebeExportedRecord take() throws InterruptedException;
    int size();
}
