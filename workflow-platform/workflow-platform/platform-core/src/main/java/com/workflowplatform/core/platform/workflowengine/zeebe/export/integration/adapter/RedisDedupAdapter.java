package com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.adapter;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.DedupPort;
import com.workflowplatform.core.shared.port.CachePort;
import java.time.Duration;
import java.util.Objects;

public final class RedisDedupAdapter implements DedupPort {

  private static final String PREFIX = "zeebe:export:dedup:";
  private static final Duration TTL = Duration.ofHours(24);

  private final CachePort cache;

  public RedisDedupAdapter(CachePort cache) {
    this.cache = Objects.requireNonNull(cache, "cache");
  }

  @Override
  public boolean alreadyProcessed(ZeebeExportedRecord record) {
    return cache.get(PREFIX + record.dedupKey(), String.class).isPresent();
  }

  @Override
  public void markProcessed(ZeebeExportedRecord record) {
    cache.put(PREFIX + record.dedupKey(), "1", TTL);
  }
}
