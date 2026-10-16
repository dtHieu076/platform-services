package com.workflowplatform.core.platform.workflowengine.zeebe.export.integration;

import java.util.List;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;

public interface DeadLetterPort {

  void record(ZeebeExportedRecord record, String reason, Throwable cause);

  default void recordBatch(
      List<ZeebeExportedRecord> records, String reason, Throwable cause) {
    for (ZeebeExportedRecord r : records) {
      record(r, reason, cause);
    }
  }
}
