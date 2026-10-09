package com.workflowplatform.core.worker.infrastructure.registry;

import com.workflowplatform.core.worker.domain.valueobject.WorkerId;
import org.springframework.stereotype.Component;

@Component
public final class WorkerRegistryKey {
  public static final String PREFIX = "worker-registry:";

  private WorkerRegistryKey() {}

  public static String of(WorkerId workerId) {
    return PREFIX + workerId.value();
  }

  public static String pattern() {
    return PREFIX + "*";
  }
}
