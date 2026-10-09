package com.workflowplatform.sdk.worker.stream;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * POJO cho tất cả WS message. Sealed interface Incoming cho Core→Worker với @JsonSubTypes cho
 * Jackson polymorphism.
 */
public final class WsMessage {
  private WsMessage() {}

  // ============================================================
  // OUTGOING (Worker → Core)
  // ============================================================
  public record Register(
      String type,
      String workerId,
      List<String> topics,
      Integer maxJobsActive,
      Long jobTimeoutMs,
      Map<String, Object> metadata) {
    public Register {
      topics = topics == null ? List.of() : List.copyOf(topics);
      metadata = metadata == null ? Map.of() : Map.copyOf(metadata);
    }

    public static Register of(
        String workerId,
        List<String> topics,
        int maxJobs,
        long timeoutMs,
        Map<String, Object> metadata) {
      return new Register("register", workerId, topics, maxJobs, timeoutMs, metadata);
    }
  }

  public record Capacity(String type, int availableSlots) {
    public static Capacity of(int slots) {
      return new Capacity("capacity", slots);
    }
  }

  public record Complete(String type, long jobKey, Map<String, Object> variables) {
    public Complete {
      variables = variables == null ? Map.of() : Map.copyOf(variables);
    }

    public static Complete of(long jobKey, Map<String, Object> variables) {
      return new Complete("complete", jobKey, variables);
    }
  }

  public record Fail(
      String type, long jobKey, String errorMessage, String errorDetails, Long retryBackoffMs) {
    public static Fail of(long jobKey, String msg, String details, Long backoffMs) {
      return new Fail("fail", jobKey, msg, details, backoffMs);
    }
  }

  public record BpmnError(
      String type,
      long jobKey,
      String errorCode,
      String errorMessage,
      Map<String, Object> variables) {
    public BpmnError {
      variables = variables == null ? Map.of() : Map.copyOf(variables);
    }

    public static BpmnError of(long jobKey, String code, String msg, Map<String, Object> vars) {
      return new BpmnError("bpmn-error", jobKey, code, msg, vars);
    }
  }

  public record Heartbeat(String type, List<Long> activeJobKeys) {
    public Heartbeat {
      activeJobKeys = activeJobKeys == null ? List.of() : List.copyOf(activeJobKeys);
    }

    public static Heartbeat of(List<Long> keys) {
      return new Heartbeat("heartbeat", keys);
    }
  }

  public record Deregister(String type, String reason) {
    public static Deregister of(String reason) {
      return new Deregister("deregister", reason);
    }
  }

  public record Pong(String type) {
    public static Pong of() {
      return new Pong("pong");
    }
  }

  // ============================================================
  // INCOMING (Core → Worker)
  // ============================================================
  @JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type", visible = true)
  @JsonSubTypes({
    @JsonSubTypes.Type(value = Registered.class, name = "registered"),
    @JsonSubTypes.Type(value = Job.class, name = "job"),
    @JsonSubTypes.Type(value = Ping.class, name = "ping"),
    @JsonSubTypes.Type(value = Shutdown.class, name = "shutdown"),
    @JsonSubTypes.Type(value = ReRegisterRequired.class, name = "re-register-required")
  })
  public sealed interface Incoming permits Registered, Job, Ping, Shutdown, ReRegisterRequired {}

  public record Registered(
      String type,
      String sessionId,
      List<String> grantedTopics,
      List<RejectedTopic> rejectedTopics,
      Instant serverTime)
      implements Incoming {
    public Registered {
      grantedTopics = grantedTopics == null ? List.of() : List.copyOf(grantedTopics);
      rejectedTopics = rejectedTopics == null ? List.of() : List.copyOf(rejectedTopics);
    }
  }

  public record RejectedTopic(String topicName, String reason) {}

  @JsonInclude(JsonInclude.Include.NON_NULL)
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
      Integer retryCount)
      implements Incoming {
    public Job {
      variables = variables == null ? Map.of() : Map.copyOf(variables);
    }
  }

  public record Ping(String type) implements Incoming {}

  public record Shutdown(String type, String reason, long gracePeriodMs) implements Incoming {}

  public record ReRegisterRequired(String type, String reason) implements Incoming {}
}
