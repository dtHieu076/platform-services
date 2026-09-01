package com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.model.ZeebeDispatchResult;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.model.ZeebeExportedRecord;

public interface ZeebeExportDispatcherPort {
    ZeebeDispatchResult dispatch(ZeebeExportedRecord record);
}
