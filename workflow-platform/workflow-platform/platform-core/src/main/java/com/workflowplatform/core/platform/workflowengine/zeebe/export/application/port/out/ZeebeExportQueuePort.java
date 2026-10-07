package com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.model.ZeebeExportedRecord;
import java.util.List;

public interface ZeebeExportQueuePort {

  void enqueue(List<ZeebeExportedRecord> records);

  ZeebeExportedRecord dequeue();

  int size();
}
