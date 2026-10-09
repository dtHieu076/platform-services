package com.workflowplatform.core.jobgateway.infrastructure.platform;

import com.workflowplatform.core.jobgateway.application.port.out.WorkerTimePort;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Component;

@Component
public final class SystemWorkerTimeAdapter implements WorkerTimePort {
  private final Clock clock;

  public SystemWorkerTimeAdapter(Clock clock) {
    this.clock = clock;
  }

  @Override
  public Instant now() {
    return clock.instant();
  }
}
