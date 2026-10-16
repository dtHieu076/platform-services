package com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.adapter;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.DedupPort;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class InMemoryDedupAdapter implements DedupPort {

  private final Set<String> processed = ConcurrentHashMap.newKeySet();

  @Override
  public boolean alreadyProcessed(ZeebeExportedRecord record) {
    return processed.contains(record.dedupKey());
  }

  @Override
  public void markProcessed(ZeebeExportedRecord record) {
    processed.add(record.dedupKey());
  }

  @Override
  public Set<String> filterAlreadyProcessed(List<String> dedupKeys) {
    Set<String> seen = new HashSet<>();
    for (String k : dedupKeys) {
      if (processed.contains(k)) seen.add(k);
    }
    return seen;
  }

  @Override
  public void markProcessedBatch(List<ZeebeExportedRecord> records) {
    for (ZeebeExportedRecord r : records) {
      processed.add(r.dedupKey());
    }
  }
}
