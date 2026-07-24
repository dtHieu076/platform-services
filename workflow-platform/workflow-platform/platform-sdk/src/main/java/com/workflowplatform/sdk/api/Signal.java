package com.workflowplatform.sdk.api;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable value object describing a signal to broadcast to a BPMN
 * Signal Event (US-074).
 *
 * <p>
 * Instances of this class are built via {@link #builder()}:
 * 
 * <pre>
 * Signal signal = Signal.builder()
 *         .name("PromotionStarted")
 *         .variable("promoId", "PROMO-2026")
 *         .variable("discount", 10)
 *         .build();
 *
 * client.signal().broadcast(signal);
 * </pre>
 *
 * <p>
 * <b>Signal vs Message</b> (BR-050):
 * <ul>
 * <li><b>Signal</b> — broadcast to <b>all</b> active subscribers at the
 * moment of publishing. No correlation key. No time-to-live.
 * Subscribers registered <b>after</b> the broadcast do NOT receive it.</li>
 * <li><b>Message</b> — targeted at a specific instance via
 * {@code correlationKey}. Retained for a configurable time-to-live
 * while waiting for a subscriber.</li>
 * </ul>
 *
 * <p>
 * Use signals for fan-out notifications
 * ("promotion started", "maintenance mode entered"), messages for
 * async callbacks ("payment received for order X").
 */
public final class Signal {

    private final String name;
    private final Map<String, Object> variables;

    private Signal(Builder builder) {
        this.name = builder.name;
        this.variables = Collections.unmodifiableMap(new LinkedHashMap<>(builder.variables));
    }

    /** Creates a new builder. */
    public static Builder builder() {
        return new Builder();
    }

    /** Returns the signal name (never null). */
    public String getName() {
        return name;
    }

    /**
     * Returns the variables broadcast alongside the signal
     * (never null, may be empty, always immutable).
     */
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
        return Objects.equals(name, s.name)
                && Objects.equals(variables, s.variables);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, variables);
    }

    @Override
    public String toString() {
        return "Signal[name=" + name
                + ", variableCount=" + variables.size()
                + "]";
    }

    // -----------------------------------------------------------------
    // Builder
    // -----------------------------------------------------------------

    /**
     * Fluent builder for {@link Signal}. Not thread-safe; construct a
     * fresh builder per call.
     */
    public static final class Builder {

        private String name;
        private final Map<String, Object> variables = new LinkedHashMap<>();

        private Builder() {
        }

        /**
         * Sets the signal name (required). Must match a BPMN
         * {@code signalName} declared on at least one Signal Event.
         */
        public Builder name(String name) {
            this.name = name;
            return this;
        }

        /**
         * Adds a single variable to the signal payload. Later calls with
         * the same key override earlier ones (last-write-wins).
         */
        public Builder variable(String key, Object value) {
            Objects.requireNonNull(key, "variable key must not be null");
            this.variables.put(key, value);
            return this;
        }

        /**
         * Copies all entries from the given map into the signal payload.
         * Passing null is a no-op.
         */
        public Builder variables(Map<String, Object> vars) {
            if (vars != null) {
                this.variables.putAll(vars);
            }
            return this;
        }

        /**
         * Builds an immutable {@link Signal}.
         *
         * @throws IllegalStateException if {@code name} is null or blank
         */
        public Signal build() {
            if (name == null || name.isBlank()) {
                throw new IllegalStateException("Signal.name is required");
            }
            return new Signal(this);
        }
    }
}