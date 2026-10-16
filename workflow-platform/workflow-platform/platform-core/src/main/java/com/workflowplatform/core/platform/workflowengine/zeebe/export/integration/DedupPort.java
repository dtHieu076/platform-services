package com.workflowplatform.core.platform.workflowengine.zeebe.export.integration;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public interface DedupPort {

  boolean alreadyProcessed(ZeebeExportedRecord record);

  void markProcessed(ZeebeExportedRecord record);

  default Set<String> filterAlreadyProcessed(List<String> dedupKeys) {
    Set<String> seen = new HashSet<>();
    for (String k : dedupKeys) {
      // Fallback: no-op nếu impl chưa hỗ trợ
    }
    return seen;
  }

  default void markProcessedBatch(List<ZeebeExportedRecord> records) {
    for (ZeebeExportedRecord r : records) {
      markProcessed(r);
    }
  }
}
