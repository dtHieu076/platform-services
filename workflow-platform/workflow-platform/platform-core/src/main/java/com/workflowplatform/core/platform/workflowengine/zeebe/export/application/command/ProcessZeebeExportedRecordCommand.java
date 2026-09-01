package com.workflowplatform.core.platform.workflowengine.zeebe.export.application.command;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.model.ZeebeExportedRecord;

public record ProcessZeebeExportedRecordCommand(ZeebeExportedRecord record) {
}
