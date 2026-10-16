package com.workflowplatform.core.platform.workflowengine.zeebe.export.integration;

import java.util.List;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;

/**
 * Cross-module contract: các module (processinstance, job, incident, usertask)
 * implement để nhận record theo valueType tương ứng.
 */
public interface ZeebeExportRecordHandler {

  String valueType();

  default boolean supports(ZeebeExportedRecord record) {
    return record != null
        && record.valueType() != null
        && record.valueType().equals(valueType());
  }

  void handle(ZeebeExportedRecord record);

  default void handleBatch(List<ZeebeExportedRecord> records) {
    if (records == null || records.isEmpty()) return;
    for (ZeebeExportedRecord r : records) {
      handle(r);
    }
  }
}
