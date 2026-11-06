package com.workflowplatform.sdk.api.transport;

import com.workflowplatform.sdk.api.model.Job;
import com.workflowplatform.sdk.api.result.FailResult;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Interface trừu tượng cho transport */
public interface JobStream {

  void start(Consumer<Job> onJobReceived);

  void stop();

  boolean awaitStop(Duration timeout) throws InterruptedException;

  boolean isRunning();

  default void reportCapacity(int availableSlots) {}

  default void reportComplete(long jobKey, Map<String, Object> variables) {}

  default void reportFail(
      long jobKey, String errorMessage, String errorDetails, Long retryBackoffMs) {}

  default void reportBpmnError(
      long jobKey, String errorCode, String errorMessage, Map<String, Object> variables) {}

  default void reportHeartbeat(List<Long> activeJobKeys) {}

  default void reportFailFull(long jobKey, FailResult result) {
    reportFail(
        jobKey,
        result.getErrorMessage(),
        result.getErrorDetails(),
        result.getRetryBackoff() != null ? result.getRetryBackoff().toMillis() : null);
  }

  default void reportHeartbeatFull(
      List<Long> activeJobKeys,
      Long ackLatencyMs,
      Integer consecutiveMisses,
      String connectionState) {
    reportHeartbeat(activeJobKeys);
  }
}
