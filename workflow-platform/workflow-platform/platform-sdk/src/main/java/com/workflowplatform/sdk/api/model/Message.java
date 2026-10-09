package com.workflowplatform.sdk.api.model;

import java.time.Duration;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** Value object cho BPMN Message (publish async callback). Builder pattern. */
public final class Message {

  private final String name;
  private final String correlationKey;
  private final Map<String, Object> variables;
  private final Duration timeToLive;
  private final String messageId;

  private Message(Builder builder) {
    this.name = builder.name;
    this.correlationKey = builder.correlationKey;
    this.variables = Collections.unmodifiableMap(new LinkedHashMap<>(builder.variables));
    this.timeToLive = builder.timeToLive;
    this.messageId = builder.messageId;
  }

  public static Builder builder() {
    return new Builder();
  }

  public String getName() {
    return name;
  }

  public String getCorrelationKey() {
    return correlationKey;
  }

  public Map<String, Object> getVariables() {
    return variables;
  }

  public Duration getTimeToLive() {
    return timeToLive;
  }

  public String getMessageId() {
    return messageId;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (!(o instanceof Message)) {
      return false;
    }
    Message m = (Message) o;
    return Objects.equals(name, m.name)
        && Objects.equals(correlationKey, m.correlationKey)
        && Objects.equals(variables, m.variables)
        && Objects.equals(timeToLive, m.timeToLive)
        && Objects.equals(messageId, m.messageId);
  }

  @Override
  public int hashCode() {
    return Objects.hash(name, correlationKey, variables, timeToLive, messageId);
  }

  @Override
  public String toString() {
    return "Message[name="
        + name
        + ", correlationKey="
        + correlationKey
        + ", variableCount="
        + variables.size()
        + ", timeToLive="
        + timeToLive
        + ", messageId="
        + messageId
        + "]";
  }

  public static final class Builder {

    private String name;
    private String correlationKey;
    private final Map<String, Object> variables = new LinkedHashMap<>();
    private Duration timeToLive;
    private String messageId;

    private Builder() {}

    public Builder name(String name) {
      this.name = name;
      return this;
    }

    public Builder correlationKey(String correlationKey) {
      this.correlationKey = correlationKey;
      return this;
    }

    public Builder variable(String key, Object value) {
      Objects.requireNonNull(key, "variable key must not be null");
      this.variables.put(key, value);
      return this;
    }

    public Builder variables(Map<String, Object> vars) {
      if (vars != null) {
        this.variables.putAll(vars);
      }
      return this;
    }

    public Builder timeToLive(Duration timeToLive) {
      this.timeToLive = timeToLive;
      return this;
    }

    public Builder messageId(String messageId) {
      this.messageId = messageId;
      return this;
    }

    public Message build() {
      if (name == null || name.isBlank()) {
        throw new IllegalStateException("Message.name is required");
      }
      return new Message(this);
    }
  }
}
