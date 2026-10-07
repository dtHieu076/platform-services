package com.workflowplatform.core.platform.workflowengine.zeebe.export.infrastructure.dispatcher;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportDedupPort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.model.ZeebeExportedRecord;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.policy.ZeebeExportDedupPolicy;
import com.workflowplatform.core.shared.application.port.out.CachePort;
import java.time.Duration;
import java.util.Objects;

public final class RedisZeebeExportDedupAdapter implements ZeebeExportDedupPort {

  private static final String PREFIX = "zeebe:export:dedup:";
  private static final Duration TTL = Duration.ofHours(24);

  private final CachePort cache;
  private final ZeebeExportDedupPolicy policy;

  public RedisZeebeExportDedupAdapter(CachePort cache, ZeebeExportDedupPolicy policy) {
    this.cache = Objects.requireNonNull(cache);
    this.policy = Objects.requireNonNull(policy);
  }

  @Override
  public boolean alreadyProcessed(ZeebeExportedRecord record) {
    return cache.get(PREFIX + policy.dedupKey(record), String.class).isPresent();
  }

  @Override
  public void markProcessed(ZeebeExportedRecord record) {
    cache.put(PREFIX + policy.dedupKey(record), "1", TTL);
  }
}
