package com.workflowplatform.sdk.worker.context;

import com.workflowplatform.sdk.api.model.Job;
import com.workflowplatform.sdk.api.model.JobKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

public final class JobContext {

  private static final ThreadLocal<JobContext> HOLDER = new ThreadLocal<>();

  private final Job job;
  private final JobLogBuffer buffer;
  private final Instant startedAt;

  private JobContext(Job job, JobLogBuffer buffer) {
    this.job = job;
    this.buffer = buffer;
    this.startedAt = Instant.now();
  }

  public static Optional<JobContext> current() {
    return Optional.ofNullable(HOLDER.get());
  }

  public static JobContext requireCurrent() {
    JobContext ctx = HOLDER.get();
    if (ctx == null) {
      throw new IllegalStateException(
          "JobContext not available — make sure the dispatcher binds the context");
    }
    return ctx;
  }

  public static Scope set(Job job, JobLogBuffer buffer) {
    JobContext previous = HOLDER.get();
    HOLDER.set(new JobContext(job, buffer));
    return new Scope(previous, false);
  }

  public JobKey jobKey() {
    return job.getJobKey();
  }

  public String topicName() {
    return job.getTopicName();
  }

  public String processInstanceId() {
    return job.getProcessInstanceId();
  }

  public Instant startedAt() {
    return startedAt;
  }

  public Duration elapsed() {
    return Duration.between(startedAt, Instant.now());
  }

  public JobLogBuffer buffer() {
    return buffer;
  }

  public void recordTrace(String message) {
    record("TRACE", message, null);
  }

  public void recordDebug(String message) {
    record("DEBUG", message, null);
  }

  public void recordInfo(String message) {
    record("INFO", message, null);
  }

  public void recordWarn(String message) {
    record("WARN", message, null);
  }

  public void recordError(String message) {
    record("ERROR", message, null);
  }

  public void recordError(String message, Throwable t) {
    record("ERROR", message, t);
  }

  private void record(String level, String message, Throwable t) {
    if (buffer == null) return;
    JobLogEntry entry =
        new JobLogEntry(
            Instant.now(),
            level,
            null,
            message,
            t == null ? null : t.getClass().getName(),
            t == null ? null : t.getMessage());
    buffer.record(job.getJobKey(), entry);
  }

  public static final class Scope implements AutoCloseable {

    private final JobContext previous;
    private final boolean noop;
    private boolean closed;

    private Scope(JobContext previous, boolean noop) {
      this.previous = previous;
      this.noop = noop;
    }

    public static Scope noop() {
      return new Scope(null, true);
    }

    @Override
    public void close() {
      if (closed || noop) return;
      closed = true;
      if (previous == null) {
        HOLDER.remove();
      } else {
        HOLDER.set(previous);
      }
    }
  }
}
