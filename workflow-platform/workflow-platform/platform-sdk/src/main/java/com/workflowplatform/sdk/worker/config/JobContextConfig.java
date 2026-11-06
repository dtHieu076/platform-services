package com.workflowplatform.sdk.worker.config;

import com.workflowplatform.sdk.worker.context.redaction.LogRedactor;
import com.workflowplatform.sdk.worker.context.redaction.RegexLogRedactor;
import java.time.Duration;

public final class JobContextConfig {

  private final int maxLinesPerJob;
  private final int maxJobsRetained;
  private final Duration retentionTtl;
  private final boolean enabled;
  private final LogRedactor redactor;
  private final boolean captureThrowables;

  private JobContextConfig(Builder b) {
    this.maxLinesPerJob = b.maxLinesPerJob;
    this.maxJobsRetained = b.maxJobsRetained;
    this.retentionTtl = b.retentionTtl;
    this.enabled = b.enabled;
    this.redactor = b.redactor != null ? b.redactor : new RegexLogRedactor();
    this.captureThrowables = b.captureThrowables;
  }

  public int maxLinesPerJob() {
    return maxLinesPerJob;
  }

  public int maxJobsRetained() {
    return maxJobsRetained;
  }

  public Duration retentionTtl() {
    return retentionTtl;
  }

  public boolean enabled() {
    return enabled;
  }

  public LogRedactor redactor() {
    return redactor;
  }

  public boolean captureThrowables() {
    return captureThrowables;
  }

  public static JobContextConfig defaults() {
    return builder().build();
  }

  public static Builder builder() {
    return new Builder();
  }

  public static final class Builder {

    private int maxLinesPerJob = 100;
    private int maxJobsRetained = 1000;
    private Duration retentionTtl = Duration.ofMinutes(10);
    private boolean enabled = true;
    private LogRedactor redactor;
    private boolean captureThrowables = true;

    private Builder() {}

    public Builder maxLinesPerJob(int v) {
      this.maxLinesPerJob = v;
      return this;
    }

    public Builder maxJobsRetained(int v) {
      this.maxJobsRetained = v;
      return this;
    }

    public Builder retentionTtl(Duration v) {
      this.retentionTtl = v;
      return this;
    }

    public Builder enabled(boolean v) {
      this.enabled = v;
      return this;
    }

    public Builder redactor(LogRedactor v) {
      this.redactor = v;
      return this;
    }

    public Builder captureThrowables(boolean v) {
      this.captureThrowables = v;
      return this;
    }

    public JobContextConfig build() {
      return new JobContextConfig(this);
    }
  }
}
