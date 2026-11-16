package com.workflowplatform.core.selfhealing.integration.joblifecycle;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface JobLifecycleSourcePort {

  List<FailedJobSignal> findFailedSince(UUID environmentId, Instant since);

  record FailedJobSignal(
      Long zeebeJobKey,
      UUID processInstanceId,
      UUID processDefinitionId,
      Integer processDefinitionVersion,
      String elementId,
      String topicName,
      String errorClass,
      String errorMessage,
      Integer retryCount,
      Integer retryRemaining,
      String workerId,
      Instant failedAt) {}
}
