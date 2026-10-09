package com.workflowplatform.sdk.spring.autoconfigure;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Configuration properties for the Workflow Platform SDK. */
@ConfigurationProperties(prefix = "workflow-platform")
public class WorkflowPlatformProperties {

  private String url;
  private String apiVersion = "v1";
  private String apiKey;
  private String environment = "dev";

  /** HTTP timeout for non-worker REST calls (message/signal/process/user-task). */
  private Duration defaultTimeout = Duration.ofSeconds(15);

  private final Worker worker = new Worker();
  private final Retry retry = new Retry();
  private final WebSocket websocket = new WebSocket();

  // -----------------------------------------------------------------
  // Top-level getters / setters
  // -----------------------------------------------------------------

  public String getUrl() {
    return url;
  }

  public void setUrl(String url) {
    this.url = url;
  }

  public String getApiVersion() {
    return apiVersion;
  }

  public void setApiVersion(String apiVersion) {
    this.apiVersion = apiVersion;
  }

  public String getApiKey() {
    return apiKey;
  }

  public void setApiKey(String apiKey) {
    this.apiKey = apiKey;
  }

  public String getEnvironment() {
    return environment;
  }

  public void setEnvironment(String environment) {
    this.environment = environment;
  }

  public Duration getDefaultTimeout() {
    return defaultTimeout;
  }

  public void setDefaultTimeout(Duration defaultTimeout) {
    this.defaultTimeout = defaultTimeout;
  }

  public Worker getWorker() {
    return worker;
  }

  public Retry getRetry() {
    return retry;
  }

  public WebSocket getWebsocket() {
    return websocket;
  }

  // -----------------------------------------------------------------
  // Nested: worker identity hints
  // -----------------------------------------------------------------

  public static class Worker {
    private String serviceName;
    private String podName;
    private String version;
    private String zone;

    public String getServiceName() {
      return serviceName;
    }

    public void setServiceName(String serviceName) {
      this.serviceName = serviceName;
    }

    public String getPodName() {
      return podName;
    }

    public void setPodName(String podName) {
      this.podName = podName;
    }

    public String getVersion() {
      return version;
    }

    public void setVersion(String version) {
      this.version = version;
    }

    public String getZone() {
      return zone;
    }

    public void setZone(String zone) {
      this.zone = zone;
    }
  }

  // -----------------------------------------------------------------
  // Nested: retry policy (HTTP REST + WS reconnect backoff use different paths)
  // -----------------------------------------------------------------

  public static class Retry {

    private int maxAttempts = 3;
    private Duration initialBackoff = Duration.ofMillis(500);
    private double multiplier = 2.0;
    private Duration maxBackoff = Duration.ofSeconds(30);
    private double jitter = 0.2;

    public int getMaxAttempts() {
      return maxAttempts;
    }

    public void setMaxAttempts(int maxAttempts) {
      this.maxAttempts = maxAttempts;
    }

    public Duration getInitialBackoff() {
      return initialBackoff;
    }

    public void setInitialBackoff(Duration v) {
      this.initialBackoff = v;
    }

    public double getMultiplier() {
      return multiplier;
    }

    public void setMultiplier(double multiplier) {
      this.multiplier = multiplier;
    }

    public Duration getMaxBackoff() {
      return maxBackoff;
    }

    public void setMaxBackoff(Duration v) {
      this.maxBackoff = v;
    }

    public double getJitter() {
      return jitter;
    }

    public void setJitter(double jitter) {
      this.jitter = jitter;
    }
  }

  // -----------------------------------------------------------------
  // Nested: WebSocket worker stream settings
  // -----------------------------------------------------------------

  public static class WebSocket {

    private Duration heartbeatInterval = Duration.ofSeconds(30);
    private Duration reconnectInitialDelay = Duration.ofSeconds(1);
    private Duration reconnectMaxDelay = Duration.ofSeconds(30);
    private Duration pingTimeout = Duration.ofSeconds(10);

    public Duration getHeartbeatInterval() {
      return heartbeatInterval;
    }

    public void setHeartbeatInterval(Duration v) {
      this.heartbeatInterval = v;
    }

    public Duration getReconnectInitialDelay() {
      return reconnectInitialDelay;
    }

    public void setReconnectInitialDelay(Duration v) {
      this.reconnectInitialDelay = v;
    }

    public Duration getReconnectMaxDelay() {
      return reconnectMaxDelay;
    }

    public void setReconnectMaxDelay(Duration v) {
      this.reconnectMaxDelay = v;
    }

    public Duration getPingTimeout() {
      return pingTimeout;
    }

    public void setPingTimeout(Duration v) {
      this.pingTimeout = v;
    }
  }
}
