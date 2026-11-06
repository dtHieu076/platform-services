package com.workflowplatform.sdk.worker.lifecycle;

import com.workflowplatform.sdk.api.model.JobKey;
import com.workflowplatform.sdk.worker.context.JobLogBuffer;
import com.workflowplatform.sdk.worker.context.JobLogEntry;
import com.workflowplatform.sdk.worker.context.redaction.LogRedactor;
import com.workflowplatform.sdk.worker.stream.WsMessage;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class ContextPullHandler {

  private final JobLogBuffer buffer;
  private final LogRedactor redactor;
  private final String workerId;

  public ContextPullHandler(JobLogBuffer buffer, LogRedactor redactor, String workerId) {
    this.buffer = Objects.requireNonNull(buffer, "buffer");
    this.redactor = Objects.requireNonNull(redactor, "redactor");
    this.workerId = workerId;
  }

  public WsMessage.ContextPullResponse handle(WsMessage.ContextPullRequest request) {
    if (request == null) {
      return WsMessage.ContextPullResponse.of(null, 0L, List.of(), null, "INVALID_REQUEST");
    }

    JobKey jobKey;
    try {
      jobKey = JobKey.of(request.jobKey());
    } catch (IllegalArgumentException ex) {
      return WsMessage.ContextPullResponse.of(
          request.requestId(), request.jobKey(), List.of(), null, "INVALID_JOB_KEY");
    }

    List<JobLogEntry> entries;
    try {
      entries =
          buffer.snapshot(
              jobKey, request.fromTs(), request.toTs(), Math.max(0, request.maxLines()));
    } catch (RuntimeException ex) {
      return WsMessage.ContextPullResponse.of(
          request.requestId(), request.jobKey(), List.of(), null, "BUFFER_ERROR");
    }

    if (entries.isEmpty()) {
      if (buffer.recent(jobKey, 1).isEmpty()) {
        return WsMessage.ContextPullResponse.of(
            request.requestId(), request.jobKey(), List.of(), null, "JOB_NOT_IN_BUFFER");
      }
      return WsMessage.ContextPullResponse.of(
          request.requestId(), request.jobKey(), List.of(), null, "NO_DATA_IN_WINDOW");
    }

    List<String> lines = new ArrayList<>(entries.size());
    for (JobLogEntry e : entries) {
      String formatted = format(e);
      String redacted = redactor.redact(formatted);
      if (redacted != null) lines.add(redacted);
    }
    return WsMessage.ContextPullResponse.of(
        request.requestId(), request.jobKey(), lines, null, null);
  }

  private static String format(JobLogEntry e) {
    Instant at = e.occurredAt();
    return String.format("[%s] %-5s %s", at, e.level(), e.message());
  }
}
