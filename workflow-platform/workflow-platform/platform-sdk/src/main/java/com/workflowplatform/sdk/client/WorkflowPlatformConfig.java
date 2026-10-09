package com.workflowplatform.sdk.client;

import com.workflowplatform.sdk.transport.retry.RetryPolicy;
import java.time.Duration;
import java.util.Objects;

/**
 * mmutable config. Chứa URL, API key, environment, timeout, retry policy, các WS tuning param. Có
 * deriveWsUrl() chuyển http(s)://host → ws(s)://host/api/v1/sdk/workers/ws.
 */
public final class WorkflowPlatformConfig {

  private final String url;
  private final String apiVersion;
  private final String apiKey;
  private final String environment;
  private final Duration defaultTimeout;
  private final RetryPolicy retryPolicy;
  private final Duration wsHeartbeatInterval;
  private final Duration wsReconnectInitialDelay;
  private final Duration wsReconnectMaxDelay;
  private final Duration wsPingTimeout;

  private WorkflowPlatformConfig(Builder b) {
    this.url = Objects.requireNonNull(b.url, "url must not be null");
    this.apiVersion = Objects.requireNonNull(b.apiVersion, "apiVersion must not be null");
    this.apiKey = b.apiKey;
    this.environment = Objects.requireNonNull(b.environment, "environment must not be null");
    this.defaultTimeout =
        Objects.requireNonNull(b.defaultTimeout, "defaultTimeout must not be null");
    this.retryPolicy = Objects.requireNonNull(b.retryPolicy, "retryPolicy must not be null");
    this.wsHeartbeatInterval = Objects.requireNonNull(b.wsHeartbeatInterval);
    this.wsReconnectInitialDelay = Objects.requireNonNull(b.wsReconnectInitialDelay);
    this.wsReconnectMaxDelay = Objects.requireNonNull(b.wsReconnectMaxDelay);
    this.wsPingTimeout = Objects.requireNonNull(b.wsPingTimeout);
    if (defaultTimeout.isNegative() || defaultTimeout.isZero()) {
      throw new IllegalArgumentException("defaultTimeout must be positive");
    }
  }

  public static Builder builder() {
    return new Builder();
  }

  // -----------------------------------------------------------------
  // Getters
  // -----------------------------------------------------------------

  public String getUrl() {
    return url;
  }

  public String getApiVersion() {
    return apiVersion;
  }

  public String getApiKey() {
    return apiKey;
  }

  public String getEnvironment() {
    return environment;
  }

  public Duration getDefaultTimeout() {
    return defaultTimeout;
  }

  public RetryPolicy getRetryPolicy() {
    return retryPolicy;
  }

  public Duration getWsHeartbeatInterval() {
    return wsHeartbeatInterval;
  }

  public Duration getWsReconnectInitialDelay() {
    return wsReconnectInitialDelay;
  }

  public Duration getWsReconnectMaxDelay() {
    return wsReconnectMaxDelay;
  }

  public Duration getWsPingTimeout() {
    return wsPingTimeout;
  }

  // -----------------------------------------------------------------
  // Builder
  // -----------------------------------------------------------------

  public static final class Builder {

    private String url;
    private String apiVersion = "v1";
    private String apiKey;
    private String environment = "dev";
    private Duration defaultTimeout = Duration.ofSeconds(10);
    private RetryPolicy retryPolicy = RetryPolicy.defaultPolicy();
    private Duration wsHeartbeatInterval = Duration.ofSeconds(30);
    private Duration wsReconnectInitialDelay = Duration.ofSeconds(1);
    private Duration wsReconnectMaxDelay = Duration.ofSeconds(30);
    private Duration wsPingTimeout = Duration.ofSeconds(10);

    private Builder() {}

    public Builder url(String url) {
      this.url = url;
      return this;
    }

    public Builder apiVersion(String apiVersion) {
      this.apiVersion = apiVersion;
      return this;
    }

    public Builder apiKey(String apiKey) {
      this.apiKey = apiKey;
      return this;
    }

    public Builder environment(String environment) {
      this.environment = environment;
      return this;
    }

    public Builder defaultTimeout(Duration defaultTimeout) {
      this.defaultTimeout = defaultTimeout;
      return this;
    }

    public Builder retryPolicy(RetryPolicy retryPolicy) {
      this.retryPolicy = retryPolicy;
      return this;
    }

    public Builder wsHeartbeatInterval(Duration v) {
      this.wsHeartbeatInterval = v;
      return this;
    }

    public Builder wsReconnectInitialDelay(Duration v) {
      this.wsReconnectInitialDelay = v;
      return this;
    }

    public Builder wsReconnectMaxDelay(Duration v) {
      this.wsReconnectMaxDelay = v;
      return this;
    }

    public Builder wsPingTimeout(Duration v) {
      this.wsPingTimeout = v;
      return this;
    }

    public WorkflowPlatformConfig build() {
      return new WorkflowPlatformConfig(this);
    }
  }

  public String deriveWsUrl() {
    String wsScheme;
    if (url.startsWith("https://")) wsScheme = "wss://";
    else if (url.startsWith("http://")) wsScheme = "ws://";
    else
      throw new IllegalStateException(
          "Cannot derive WebSocket URL from base URL: "
              + url
              + " (expected http:// or https:// prefix)");

    String stripped = url.replaceFirst("^https?://", "");
    if (stripped.endsWith("/")) stripped = stripped.substring(0, stripped.length() - 1);
    return wsScheme + stripped + "/api/" + apiVersion + "/sdk/workers/ws";
  }
}
