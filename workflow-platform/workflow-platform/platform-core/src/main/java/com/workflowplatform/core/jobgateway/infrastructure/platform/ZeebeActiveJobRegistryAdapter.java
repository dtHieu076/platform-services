package com.workflowplatform.core.jobgateway.infrastructure.platform;

import com.workflowplatform.core.jobgateway.application.port.out.ActiveJobRegistryPort;
import com.workflowplatform.core.jobgateway.application.port.out.JobTimeoutPort;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public final class ZeebeActiveJobRegistryAdapter implements ActiveJobRegistryPort {

  private final JobTimeoutPort timeoutPort;
  private final long defaultTimeoutMs;

  public ZeebeActiveJobRegistryAdapter(
      JobTimeoutPort timeoutPort,
      @Value("${platform.zeebe.job-extend-timeout-ms:300000}") long defaultTimeoutMs) {
    this.timeoutPort = Objects.requireNonNull(timeoutPort, "timeoutPort");
    this.defaultTimeoutMs = defaultTimeoutMs;
  }

  @Override
  public int extendDeadlines(String workerId, List<Long> activeJobKeys) {
    if (activeJobKeys == null || activeJobKeys.isEmpty()) {
      return 0;
    }

    int extended = 0;
    for (Long jobKey : activeJobKeys) {
      if (jobKey == null || jobKey <= 0) {
        continue;
      }
      if (timeoutPort.updateJobTimeout(jobKey, Duration.ofMillis(defaultTimeoutMs))) {
        extended++;
      }
    }

    log.debug(
        "deadlines_extended workerId={} requested={} extended={} timeoutMs={}",
        workerId,
        activeJobKeys.size(),
        extended,
        defaultTimeoutMs);

    return extended;
  }
}
