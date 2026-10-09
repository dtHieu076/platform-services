package com.workflowplatform.sdk.api.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** Value object cho BPMN Signal (broadcast 1-nhiều). */
public final class Signal {

  private final String name;
  private final Map<String, Object> variables;

  private Signal(Builder builder) {
    this.name = builder.name;
    this.variables = Collections.unmodifiableMap(new LinkedHashMap<>(builder.variables));
  }

  public static Builder builder() {
    return new Builder();
  }

  public String getName() {
    return name;
  }

  public Map<String, Object> getVariables() {
    return variables;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (!(o instanceof Signal)) {
      return false;
    }
    Signal s = (Signal) o;
    return Objects.equals(name, s.name) && Objects.equals(variables, s.variables);
  }

  @Override
  public int hashCode() {
    return Objects.hash(name, variables);
  }

  @Override
  public String toString() {
    return "Signal[name=" + name + ", variableCount=" + variables.size() + "]";
  }

  public static final class Builder {

    private String name;
    private final Map<String, Object> variables = new LinkedHashMap<>();

    private Builder() {}

    public Builder name(String name) {
      this.name = name;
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

    public Signal build() {
      if (name == null || name.isBlank()) {
        throw new IllegalStateException("Signal.name is required");
      }
      return new Signal(this);
    }
  }
}
