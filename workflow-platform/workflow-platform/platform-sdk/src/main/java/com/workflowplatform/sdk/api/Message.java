package com.workflowplatform.sdk.api;

import java.time.Duration;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable value object describing a message to be published to a BPMN
 * Message Event (US-073).
 *
 * <p>
 * Instances of this class are built via {@link #builder()}:
 * 
 * <pre>
 * Message msg = Message.builder()
 *         .name("PaymentCallback")
 *         .correlationKey("ORD-123")
 *         .variable("paidAt", Instant.now())
 *         .variable("txId", "TX-999")
 *         .timeToLive(Duration.ofMinutes(10))
 *         .messageId("BANK-CALLBACK-ORD-123")
 *         .build();
 *
 * client.message().publish(msg);
 * </pre>
 *
 * <p>
 * <b>Semantics reminder</b> (see US-073):
 * <ul>
 * <li><b>name</b> — required, must match the {@code messageName} declared
 * on the BPMN Message Event;</li>
 * <li><b>correlationKey</b> — optional; when present, the message is
 * delivered only to instances whose correlation expression evaluates
 * to the same value (point-to-point);</li>
 * <li><b>timeToLive</b> — how long the message is kept by the engine
 * waiting for a subscriber; defaults to 1 hour when unspecified;</li>
 * <li><b>messageId</b> — optional idempotency key; a second publish with
 * the same messageId is silently deduplicated by Zeebe.</li>
 * </ul>
 */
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

    /** Creates a new builder. */
    public static Builder builder() {
        return new Builder();
    }

    /** Returns the message name (never null). */
    public String getName() {
        return name;
    }

    /** Returns the correlation key, or null if this is a broadcast within scope. */
    public String getCorrelationKey() {
        return correlationKey;
    }

    /**
     * Returns the variables to merge into the receiving instance
     * (never null, may be empty, always immutable).
     */
    public Map<String, Object> getVariables() {
        return variables;
    }

    /**
     * Returns the time-to-live, or null to accept the Platform default
     * (typically 1 hour).
     */
    public Duration getTimeToLive() {
        return timeToLive;
    }

    /** Returns the idempotency message id, or null if not set. */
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
        return "Message[name=" + name
                + ", correlationKey=" + correlationKey
                + ", variableCount=" + variables.size()
                + ", timeToLive=" + timeToLive
                + ", messageId=" + messageId
                + "]";
    }

    // -----------------------------------------------------------------
    // Builder
    // -----------------------------------------------------------------

    /**
     * Fluent builder for {@link Message}. Not thread-safe; construct a
     * fresh builder per call.
     */
    public static final class Builder {

        private String name;
        private String correlationKey;
        private final Map<String, Object> variables = new LinkedHashMap<>();
        private Duration timeToLive;
        private String messageId;

        private Builder() {
        }

        /**
         * Sets the message name (required). Must match the BPMN
         * {@code messageName} declared on the target Message Event.
         */
        public Builder name(String name) {
            this.name = name;
            return this;
        }

        /** Sets the correlation key (optional). */
        public Builder correlationKey(String correlationKey) {
            this.correlationKey = correlationKey;
            return this;
        }

        /**
         * Adds a single variable to the message payload. Later calls with
         * the same key override earlier ones (last-write-wins).
         */
        public Builder variable(String key, Object value) {
            Objects.requireNonNull(key, "variable key must not be null");
            this.variables.put(key, value);
            return this;
        }

        /**
         * Copies all entries from the given map into the message payload.
         * Passing null is a no-op.
         */
        public Builder variables(Map<String, Object> vars) {
            if (vars != null) {
                this.variables.putAll(vars);
            }
            return this;
        }

        /**
         * Sets how long the engine should retain the message waiting for a
         * subscriber. Passing null uses the Platform default.
         */
        public Builder timeToLive(Duration timeToLive) {
            this.timeToLive = timeToLive;
            return this;
        }

        /**
         * Sets the idempotency message id. A second publish with the same
         * id is silently deduplicated.
         */
        public Builder messageId(String messageId) {
            this.messageId = messageId;
            return this;
        }

        /**
         * Builds an immutable {@link Message}.
         *
         * @throws IllegalStateException if {@code name} is null or blank
         */
        public Message build() {
            if (name == null || name.isBlank()) {
                throw new IllegalStateException("Message.name is required");
            }
            return new Message(this);
        }
    }
}