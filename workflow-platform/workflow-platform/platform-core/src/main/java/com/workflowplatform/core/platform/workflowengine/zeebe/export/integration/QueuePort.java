package com.workflowplatform.core.platform.workflowengine.zeebe.export.integration;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import java.util.List;

public interface QueuePort {

  void enqueue(List<ZeebeExportedRecord> records);

  ZeebeExportedRecord dequeue();

  int size();
}
