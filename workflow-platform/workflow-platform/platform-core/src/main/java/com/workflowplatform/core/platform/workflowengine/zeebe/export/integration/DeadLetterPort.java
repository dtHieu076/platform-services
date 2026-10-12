package com.workflowplatform.core.platform.workflowengine.zeebe.export.integration;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;

public interface DeadLetterPort {

  void record(ZeebeExportedRecord record, String reason, Throwable cause);
}
