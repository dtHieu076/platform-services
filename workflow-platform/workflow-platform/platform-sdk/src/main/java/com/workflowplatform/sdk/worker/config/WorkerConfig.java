package com.workflowplatform.sdk.worker.config;

import java.time.Duration;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class WorkerConfig {

  private final String workerId;
  private final String serviceName;
  private final String podName;
  private final String version;
  private final String zone;
  private final List<String> topics;
  private final int maxJobsActive;
  private final long jobTimeoutMs;
  private final Duration longPollTimeout;
  private final Set<String> features;

  private WorkerConfig(Builder b) {
    this.workerId = Objects.requireNonNull(b.workerId, "workerId must not be null");
    this.serviceName = b.serviceName;
    this.podName = b.podName;
    this.version = b.version;
    this.zone = b.zone;
    this.topics = List.copyOf(Objects.requireNonNull(b.topics, "topics must not be null"));
    this.maxJobsActive = b.maxJobsActive;
    this.jobTimeoutMs = b.jobTimeoutMs;
    this.longPollTimeout =
        Objects.requireNonNull(b.longPollTimeout, "longPollTimeout must not be null");
    this.features = b.features == null ? Set.of() : Set.copyOf(b.features);
    validate();
  }

  private void validate() {
    if (workerId.isBlank()) {
      throw new IllegalArgumentException("workerId must not be blank");
    }
    if (topics.isEmpty()) {
      throw new IllegalArgumentException("topics must not be empty");
    }
    if (maxJobsActive <= 0) {
      throw new IllegalArgumentException("maxJobsActive must be positive, got: " + maxJobsActive);
    }
    if (jobTimeoutMs <= 0) {
      throw new IllegalArgumentException("jobTimeoutMs must be positive, got: " + jobTimeoutMs);
    }
    if (longPollTimeout.isNegative() || longPollTimeout.isZero()) {
      throw new IllegalArgumentException(
          "longPollTimeout must be positive, got: " + longPollTimeout);
    }
  }

  public static Builder builder() {
    return new Builder();
  }

  // -----------------------------------------------------------------
  // Getters
  // -----------------------------------------------------------------

  public String getWorkerId() {
    return workerId;
  }

  public String getServiceName() {
    return serviceName;
  }

  public String getPodName() {
    return podName;
  }

  public String getVersion() {
    return version;
  }

  public String getZone() {
    return zone;
  }

  public List<String> getTopics() {
    return topics;
  }

  public int getMaxJobsActive() {
    return maxJobsActive;
  }

  public long getJobTimeoutMs() {
    return jobTimeoutMs;
  }

  public Duration getLongPollTimeout() {
    return longPollTimeout;
  }

  public Set<String> getFeatures() {
    return features;
  }

  public Map<String, Object> toMetadata() {
    Map<String, Object> md = new LinkedHashMap<>();
    if (serviceName != null) md.put("serviceName", serviceName);
    if (podName != null) md.put("podName", podName);
    if (version != null) md.put("version", version);
    if (zone != null) md.put("zone", zone);
    md.put("startedAt", java.time.Instant.now().toString());
    md.put("sdkVersion", sdkVersion());
    if (features != null && !features.isEmpty()) {
      md.put("features", List.copyOf(features));
    }
    return Collections.unmodifiableMap(md);
  }

  static String sdkVersion() {
    String v = WorkerConfig.class.getPackage().getImplementationVersion();
    return v != null ? v : "unknown";
  }

  // -----------------------------------------------------------------
  // Builder
  // -----------------------------------------------------------------

  public static final class Builder {

    private String workerId;
    private String serviceName;
    private String podName;
    private String version;
    private String zone;
    private List<String> topics = List.of();
    private int maxJobsActive = 10;
    private long jobTimeoutMs = 300_000L;
    private Duration longPollTimeout = Duration.ofSeconds(30);
    private Set<String> features = Set.of();

    private Builder() {}

    public Builder workerId(String workerId) {
      this.workerId = workerId;
      return this;
    }

    public Builder serviceName(String serviceName) {
      this.serviceName = serviceName;
      return this;
    }

    public Builder podName(String podName) {
      this.podName = podName;
      return this;
    }

    public Builder version(String version) {
      this.version = version;
      return this;
    }

    public Builder zone(String zone) {
      this.zone = zone;
      return this;
    }

    public Builder topics(List<String> topics) {
      this.topics = topics;
      return this;
    }

    public Builder maxJobsActive(int maxJobsActive) {
      this.maxJobsActive = maxJobsActive;
      return this;
    }

    public Builder jobTimeoutMs(long jobTimeoutMs) {
      this.jobTimeoutMs = jobTimeoutMs;
      return this;
    }

    public Builder longPollTimeout(Duration longPollTimeout) {
      this.longPollTimeout = longPollTimeout;
      return this;
    }

    public Builder features(Set<String> features) {
      this.features = features;
      return this;
    }

    public WorkerConfig build() {
      return new WorkerConfig(this);
    }
  }
}
