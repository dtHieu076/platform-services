package com.workflowplatform.core.jobgateway.dto;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class WsMessages {

  private WsMessages() {}

  // ============================================================
  // INCOMING (Worker → Core)
  // ============================================================

  @JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type", visible = true)
  @JsonSubTypes({
    @JsonSubTypes.Type(value = Register.class, name = "register"),
    @JsonSubTypes.Type(value = Capacity.class, name = "capacity"),
    @JsonSubTypes.Type(value = Complete.class, name = "complete"),
    @JsonSubTypes.Type(value = Fail.class, name = "fail"),
    @JsonSubTypes.Type(value = BpmnError.class, name = "bpmn-error"),
    @JsonSubTypes.Type(value = Heartbeat.class, name = "heartbeat"),
    @JsonSubTypes.Type(value = Deregister.class, name = "deregister"),
    @JsonSubTypes.Type(value = Pong.class, name = "pong"),

    // Worker → Core: Context Pull response
    @JsonSubTypes.Type(value = ContextPullResponse.class, name = "context-pull-response")
  })
  public sealed interface Incoming
      permits Register,
          Capacity,
          Complete,
          Fail,
          BpmnError,
          Heartbeat,
          Deregister,
          Pong,
          ContextPullResponse {}

  public record Register(
      String workerId,
      List<String> topics,
      Integer maxJobsActive,
      Long jobTimeoutMs,
      Map<String, Object> metadata)
      implements Incoming {

    public Register {
      topics = topics == null ? List.of() : List.copyOf(topics);
      metadata = metadata == null ? Map.of() : Map.copyOf(metadata);
    }
  }

  public record Capacity(int availableSlots) implements Incoming {}

  public record Complete(long jobKey, Map<String, Object> variables) implements Incoming {

    public Complete {
      variables = variables == null ? Map.of() : Map.copyOf(variables);
    }
  }

  public record Fail(
      long jobKey,
      String errorMessage,
      String errorDetails,
      Long retryBackoffMs,
      String throwableClass,
      String stackTraceText,
      List<String> logLines,
      Long durationMs)
      implements Incoming {

    public Fail {
      logLines = logLines == null ? List.of() : List.copyOf(logLines);
    }
  }

  public record BpmnError(
      long jobKey, String errorCode, String errorMessage, Map<String, Object> variables)
      implements Incoming {

    public BpmnError {
      variables = variables == null ? Map.of() : Map.copyOf(variables);
    }
  }

  public record Heartbeat(List<Long> activeJobKeys) implements Incoming {

    public Heartbeat {
      activeJobKeys = activeJobKeys == null ? List.of() : List.copyOf(activeJobKeys);
    }
  }

  public record Deregister(String reason) implements Incoming {}

  public record Pong() implements Incoming {}

  // ============================================================
  // CONTEXT PULL
  // ============================================================

  /**
   * Core → Worker
   *
   * <p>Request worker logs for a specific Job.
   */
  public record ContextPullRequest(
      String type, String requestId, long jobKey, String fromTs, String toTs, int maxLines) {

    public static ContextPullRequest of(
        String id, long jobKey, String from, String to, int maxLines) {

      return new ContextPullRequest("context-pull-request", id, jobKey, from, to, maxLines);
    }
  }

  /**
   * Worker → Core
   *
   * <p>Response containing logs and stack trace.
   */
  public record ContextPullResponse(
      String type,
      String requestId,
      long jobKey,
      List<String> logLines,
      String stackTrace,
      String errorReason)
      implements Incoming {

    public ContextPullResponse {
      logLines = logLines == null ? List.of() : List.copyOf(logLines);
    }

    /** Compatibility constructor for existing code using the old structure. */
    public ContextPullResponse(
        String requestId,
        long jobKey,
        List<String> logLines,
        String stackTrace,
        String errorReason) {

      this("context-pull-response", requestId, jobKey, logLines, stackTrace, errorReason);
    }
  }

  // ============================================================
  // OUTGOING (Core → Worker)
  // ============================================================

  public record Registered(
      String type,
      String sessionId,
      List<String> grantedTopics,
      List<RejectedTopic> rejectedTopics,
      Instant serverTime) {

    public static Registered of(
        String sessionId, List<String> granted, List<RejectedTopic> rejected) {

      return new Registered(
          "registered", sessionId, List.copyOf(granted), List.copyOf(rejected), Instant.now());
    }
  }

  public record RejectedTopic(String topicName, String reason) {}

  public record Job(
      String type,
      Long jobKey,
      String topicName,
      String processInstanceId,
      String processKey,
      String elementId,
      String elementName,
      Long elementInstanceKey,
      Map<String, Object> variables,
      Instant deadline,
      Integer retryCount) {

    public static Job of(
        Long jobKey,
        String topicName,
        String processInstanceId,
        String processKey,
        String elementId,
        String elementName,
        Long elementInstanceKey,
        Map<String, Object> variables,
        Instant deadline,
        Integer retryCount) {

      return new Job(
          "job",
          jobKey,
          topicName,
          processInstanceId,
          processKey,
          elementId,
          elementName,
          elementInstanceKey,
          variables == null ? Map.of() : variables,
          deadline,
          retryCount);
    }
  }

  public record Ping(String type) {

    public static Ping of() {
      return new Ping("ping");
    }
  }

  public record Shutdown(String type, String reason, long gracePeriodMs) {

    public static Shutdown of(String reason, long graceMs) {
      return new Shutdown("shutdown", reason, graceMs);
    }
  }

  public record ReRegisterRequired(String type, String reason) {

    public static ReRegisterRequired of(String reason) {
      return new ReRegisterRequired("re-register-required", reason);
    }
  }
}
