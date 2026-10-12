package com.workflowplatform.core.platform.workflowengine.zeebe.export.integration;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;

public interface DedupPort {

  boolean alreadyProcessed(ZeebeExportedRecord record);

  void markProcessed(ZeebeExportedRecord record);
}
