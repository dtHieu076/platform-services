package com.workflowplatform.core.jobgateway.infrastructure.platform;

import com.workflowplatform.core.jobgateway.application.port.out.JobTimeoutPort;
import com.workflowplatform.core.platform.workflowengine.zeebe.error.ZeebeExceptionTranslator;
import io.camunda.zeebe.client.ZeebeClient;
import java.time.Duration;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ZeebeJobTimeoutAdapter implements JobTimeoutPort {

  private final ZeebeClient zeebeClient;
  private final ZeebeExceptionTranslator exceptions;

  @Override
  public boolean updateJobTimeout(long jobKey, Duration newTimeout) {
    Objects.requireNonNull(newTimeout, "newTimeout");
    if (jobKey <= 0) {
      return false;
    }
    try {
      exceptions.execute(
          "update job timeout",
          () -> zeebeClient.newUpdateTimeoutCommand(jobKey).timeout(newTimeout).send().join());
      return true;
    } catch (RuntimeException e) {
      log.warn(
          "job_timeout_update_failed jobKey={} timeout={} error={}",
          jobKey,
          newTimeout,
          e.getMessage());
      return false;
    }
  }
}
