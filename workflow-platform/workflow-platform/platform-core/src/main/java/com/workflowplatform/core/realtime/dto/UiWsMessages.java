package com.workflowplatform.core.realtime.dto;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class UiWsMessages {
  private UiWsMessages() {}

  // ============================================================
  // INCOMING (UI → Core)
  // ============================================================

  @JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type", visible = true)
  @JsonSubTypes({
    @JsonSubTypes.Type(value = Subscribe.class, name = "subscribe"),
    @JsonSubTypes.Type(value = Unsubscribe.class, name = "unsubscribe"),
    @JsonSubTypes.Type(value = Ping.class, name = "ping")
  })
  public sealed interface Incoming permits Subscribe, Unsubscribe, Ping {}

  public record Subscribe(List<String> topics) implements Incoming {
    public Subscribe {
      topics = topics == null ? List.of() : List.copyOf(topics);
    }
  }

  public record Unsubscribe(List<String> topics) implements Incoming {
    public Unsubscribe {
      topics = topics == null ? List.of() : List.copyOf(topics);
    }
  }

  public record Ping() implements Incoming {}

  // ============================================================
  // OUTGOING (Core → UI)
  // ============================================================

  public record Subscribed(String type, List<String> topics) {
    public static Subscribed of(List<String> topics) {
      return new Subscribed("subscribed", List.copyOf(topics));
    }
  }

  public record Event(String type, String topic, Map<String, Object> payload, Instant occurredAt) {
    public static Event of(String topic, Map<String, Object> payload) {
      return new Event("event", topic, payload == null ? Map.of() : payload, Instant.now());
    }
  }

  public record Pong(String type) {
    public static Pong of() {
      return new Pong("pong");
    }
  }
}
