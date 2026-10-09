package com.workflowplatform.sdk.api.transport;

import com.workflowplatform.sdk.api.model.Job;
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
}
