package com.workflowplatform.core.worker.repository.redis;

/** Namespace builder cho Redis key của worker registry. */
public final class WorkerRegistryKey {

  public static final String PREFIX = "worker-registry:";

  private WorkerRegistryKey() {}

  public static String of(String workerId) {
    return PREFIX + workerId;
  }

  public static String pattern() {
    return PREFIX + "*";
  }
}
