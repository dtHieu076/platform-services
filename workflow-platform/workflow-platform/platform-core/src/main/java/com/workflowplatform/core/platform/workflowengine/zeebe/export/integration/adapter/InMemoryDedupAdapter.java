package com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.adapter;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.DedupPort;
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
}
