package com.workflowplatform.core.selfhealing.pipeline.detection.detector;

import com.workflowplatform.core.selfhealing.domain.enums.FailureSeverity;
import com.workflowplatform.core.selfhealing.domain.enums.FailureType;
import com.workflowplatform.core.selfhealing.domain.vo.DetectionSignal;
import com.workflowplatform.core.selfhealing.integration.joblifecycle.JobLifecycleSourcePort;
import com.workflowplatform.core.selfhealing.integration.joblifecycle.JobLifecycleSourcePort.FailedJobSignal;
import com.workflowplatform.core.selfhealing.pipeline.detection.SignalDetector;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class JobFailedDetector implements SignalDetector {

  private final JobLifecycleSourcePort jobs;

  @Override
  public FailureType type() {
    return FailureType.JOB_FAILED;
  }

  @Override
  public List<DetectionSignal> detect(UUID environmentId, Instant since) {
    return jobs.findFailedSince(environmentId, since).stream()
        .map(s -> toSignal(environmentId, s))
        .toList();
  }

  private DetectionSignal toSignal(UUID envId, FailedJobSignal s) {
    Map<String, Object> evidence =
        Map.of(
            "jobKey", s.zeebeJobKey() == null ? 0L : s.zeebeJobKey(),
            "retryCount", s.retryCount() == null ? 0 : s.retryCount(),
            "retryRemaining", s.retryRemaining() == null ? 0 : s.retryRemaining());
    return new DetectionSignal(
        FailureType.JOB_FAILED,
        envId,
        s.processInstanceId(),
        s.processDefinitionId(),
        s.processDefinitionVersion(),
        s.elementId(),
        s.topicName(),
        s.errorMessage(),
        s.errorClass(),
        FailureSeverity.HIGH,
        s.errorClass(),
        evidence,
        s.failedAt());
  }
}
