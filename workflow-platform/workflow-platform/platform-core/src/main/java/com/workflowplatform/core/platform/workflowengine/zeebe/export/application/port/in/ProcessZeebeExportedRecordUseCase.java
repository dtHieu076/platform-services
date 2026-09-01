package com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.in;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.command.ProcessZeebeExportedRecordCommand;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.model.ZeebeDispatchResult;

public interface ProcessZeebeExportedRecordUseCase {
    ZeebeDispatchResult execute(ProcessZeebeExportedRecordCommand command);
}
