package com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.model.ZeebeExportedRecord;

public interface ZeebeExportRecordHandler {
    String valueType();
    default boolean supports(ZeebeExportedRecord record) {
        return record != null && record.valueType() != null && record.valueType().is(valueType());
    }
    void handle(ZeebeExportedRecord record);
}
