package com.workflowplatform.core.worker.dto.response;

import java.time.Instant;

public record WorkerHeartbeatResponse(
    boolean acknowledged, boolean requiresReregister, Instant lastHeartbeat) {

  public static WorkerHeartbeatResponse acknowledged(Instant lastHeartbeat) {
    return new WorkerHeartbeatResponse(true, false, lastHeartbeat);
  }

  public static WorkerHeartbeatResponse notRegistered() {
    return new WorkerHeartbeatResponse(false, true, null);
  }
}
