package com.workflowplatform.sdk.api;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import com.workflowplatform.sdk.api.exception.MissingVariableException;
import com.workflowplatform.sdk.api.exception.VariableTypeException;

/**
 * Snapshot of a single Zeebe job activated by the Platform and dispatched
 * to a handler.
 *
 * <p>
 * A Job is <b>immutable</b> and carries everything the handler needs
 * to do its work:
 * <ul>
 * <li>identifying metadata ({@link #getJobKey()},
 * {@link #getTopicName()}, {@link #getProcessInstanceId()},
 * {@link #getElementId()});</li>
 * <li>execution context ({@link #getDeadline()},
 * {@link #getRetryCount()},
 * {@link #getCorrelationId()});</li>
 * <li>input {@linkplain #getVariables() variables} together with
 * type-safe helpers such as {@link #getStringRequired(String)},
 * {@link #getBigDecimalRequired(String)} and
 * {@link #getAs(Class)}.</li>
 * </ul>
 *
 * <p>
 * <b>Handler DSL (US-055):</b>
 * 
 * <pre>
 *   {@literal @}JobHandler(topic = "payment-process")
 *   public JobResult handle(Job job) {
 *       String orderId  = job.getStringRequired("orderId");
 *       BigDecimal amt  = job.getBigDecimalRequired("amount");
 *       String currency = job.getString("currency", "VND");
 *
 *       // Or deserialize the whole variable map into a POJO:
 *       PaymentInput input = job.getAs(PaymentInput.class);
 *
 *       return JobResult.complete(Map.of("paidAt", Instant.now()));
 *   }
 * </pre>
 *
 * <p>
 * Variable getters follow the <b>"required + optional" pattern</b>:
 * <ul>
 * <li>{@code getXxxRequired(name)} throws
 * {@link MissingVariableException} when the variable is absent and
 * {@link VariableTypeException} when the value cannot be coerced;</li>
 * <li>{@code getXxx(name, defaultValue)} returns the default when the
 * variable is absent, and throws
 * {@link VariableTypeException} only when a present value fails
 * coercion.</li>
 * </ul>
 *
 * <p>
 * There is deliberately no {@code getXxxNullable(name)}. Callers who
 * really want the raw {@code Object} can go through {@link #getVariables()}
 * and do their own null-check.
 */
public final class Job {

    // -----------------------------------------------------------------
    // Metadata fields
    // -----------------------------------------------------------------

    private final JobKey jobKey;
    private final String topicName;
    private final String processInstanceId;
    private final String processKey;
    private final Integer processVersion;
    private final String elementId;
    private final String elementName;
    private final Long elementInstanceKey;
    private final Instant deadline;
    private final Integer retryCount;
    private final String correlationId;
    private final Map<String, Object> variables;
    private final VariableConverter converter;

    // -----------------------------------------------------------------
    // Construction
    // -----------------------------------------------------------------

    private Job(Builder b) {
        this.jobKey = Objects.requireNonNull(b.jobKey, "jobKey must not be null");
        this.topicName = Objects.requireNonNull(b.topicName, "topicName must not be null");
        this.processInstanceId = b.processInstanceId;
        this.processKey = b.processKey;
        this.processVersion = b.processVersion;
        this.elementId = b.elementId;
        this.elementName = b.elementName;
        this.elementInstanceKey = b.elementInstanceKey;
        this.deadline = b.deadline;
        this.retryCount = b.retryCount;
        this.correlationId = b.correlationId;
        this.variables = b.variables == null || b.variables.isEmpty()
                ? Collections.emptyMap()
                : Collections.unmodifiableMap(new LinkedHashMap<>(b.variables));
        this.converter = b.converter;
    }

    /** Creates a new builder. */
    public static Builder builder() {
        return new Builder();
    }

    // -----------------------------------------------------------------
    // Section 1: Identifying metadata
    // -----------------------------------------------------------------

    /** Returns the type-safe wrapper around the Zeebe job key. */
    public JobKey getJobKey() {
        return jobKey;
    }

    /** Returns the topic (a.k.a. Zeebe job type) this job was activated for. */
    public String getTopicName() {
        return topicName;
    }

    /**
     * Returns the Platform-generated process instance id, or null if
     * the job was activated without a linked instance (rare — only in
     * test scenarios).
     */
    public String getProcessInstanceId() {
        return processInstanceId;
    }

    /** Returns the BPMN process id (e.g. "order-flow"), or null if unknown. */
    public String getProcessKey() {
        return processKey;
    }

    /** Returns the deployed process version, or null if unknown. */
    public Integer getProcessVersion() {
        return processVersion;
    }

    /**
     * Returns the BPMN element id of the Service Task that produced this
     * job (e.g. "Task_ProcessPayment"). Never null on a real job.
     */
    public String getElementId() {
        return elementId;
    }

    /**
     * Returns the BPMN element display name, or null if the BPMN did not set one.
     */
    public String getElementName() {
        return elementName;
    }

    /**
     * Returns the Zeebe element instance key. Advanced use only — needed
     * when the handler wants to scope a variable override (US-021) to the
     * enclosing element instance rather than the process instance.
     */
    public Long getElementInstanceKey() {
        return elementInstanceKey;
    }

    // -----------------------------------------------------------------
    // Section 2: Execution context
    // -----------------------------------------------------------------

    /**
     * Returns the deadline by which the handler must call complete/fail/
     * throwBpmnError. If the deadline expires first, Zeebe releases the
     * lock and another worker may pick the job up.
     *
     * <p>
     * Handlers that expect to run longer than the topic's configured
     * timeout should coordinate with the heartbeat loop (US-048) to
     * extend the deadline.
     */
    public Instant getDeadline() {
        return deadline;
    }

    /**
     * Returns the number of times this job has already been retried, or
     * null if the count is unknown.
     */
    public Integer getRetryCount() {
        return retryCount;
    }

    /**
     * Returns the correlation ID attached to this job, or null if none.
     *
     * <p>
     * The SDK auto-binds this value to {@link CorrelationContext}
     * before invoking the handler, so most callers do not need to read
     * it directly. Reading it here is only useful when the handler wants
     * to attach it to an outbound HTTP call that does NOT go through the
     * SDK's HTTP client.
     */
    public String getCorrelationId() {
        return correlationId;
    }

    // -----------------------------------------------------------------
    // Section 3: Variables — raw access
    // -----------------------------------------------------------------

    /**
     * Returns the full variables map (never null, may be empty, always
     * immutable). Prefer the type-safe helpers below for named lookups.
     */
    public Map<String, Object> getVariables() {
        return variables;
    }

    /**
     * Returns true when the given variable is present on this job, even
     * if its value is null.
     */
    public boolean hasVariable(String name) {
        return variables.containsKey(name);
    }

    // -----------------------------------------------------------------
    // Section 4: Variables — required (throw on missing)
    // -----------------------------------------------------------------

    public String getStringRequired(String name) {
        return getVariableRequired(name, String.class);
    }

    public Long getLongRequired(String name) {
        return getVariableRequired(name, Long.class);
    }

    public Integer getIntegerRequired(String name) {
        return getVariableRequired(name, Integer.class);
    }

    public Boolean getBooleanRequired(String name) {
        return getVariableRequired(name, Boolean.class);
    }

    public BigDecimal getBigDecimalRequired(String name) {
        return getVariableRequired(name, BigDecimal.class);
    }

    public Instant getInstantRequired(String name) {
        return getVariableRequired(name, Instant.class);
    }

    public LocalDate getLocalDateRequired(String name) {
        return getVariableRequired(name, LocalDate.class);
    }

    public LocalDateTime getLocalDateTimeRequired(String name) {
        return getVariableRequired(name, LocalDateTime.class);
    }

    /**
     * Returns the named variable coerced to the given type, throwing when
     * absent or when coercion fails. This is the extension point every
     * typed {@code getXxxRequired} helper delegates to; call it directly
     * for enums or other types not covered by the shortcuts.
     */
    public <T> T getVariableRequired(String name, Class<T> type) {
        Objects.requireNonNull(name, "variable name must not be null");
        Objects.requireNonNull(type, "type must not be null");
        if (!variables.containsKey(name)) {
            throw new MissingVariableException(
                    name,
                    /* handlerName */ null,
                    /* parameterName */ null,
                    variables.keySet().stream().toList(),
                    jobKey.asLong(),
                    "Required variable '" + name + "' is missing on job " + jobKey.asLong()
                            + ". Available: " + variables.keySet());
        }
        Object raw = variables.get(name);
        return coerce(name, raw, type);
    }

    // -----------------------------------------------------------------
    // Section 5: Variables — optional (with default on missing)
    // -----------------------------------------------------------------

    public String getString(String name, String defaultValue) {
        return getVariable(name, String.class, defaultValue);
    }

    public Long getLong(String name, Long defaultValue) {
        return getVariable(name, Long.class, defaultValue);
    }

    public Integer getInteger(String name, Integer defaultValue) {
        return getVariable(name, Integer.class, defaultValue);
    }

    public Boolean getBoolean(String name, Boolean defaultValue) {
        return getVariable(name, Boolean.class, defaultValue);
    }

    public BigDecimal getBigDecimal(String name, BigDecimal defaultValue) {
        return getVariable(name, BigDecimal.class, defaultValue);
    }

    /**
     * Returns the named variable coerced to the given type, or the given
     * default when the variable is absent. A present value that fails
     * coercion still throws {@link VariableTypeException} — the default
     * only kicks in for missing variables.
     */
    public <T> T getVariable(String name, Class<T> type, T defaultValue) {
        Objects.requireNonNull(name, "variable name must not be null");
        Objects.requireNonNull(type, "type must not be null");
        if (!variables.containsKey(name)) {
            return defaultValue;
        }
        Object raw = variables.get(name);
        if (raw == null) {
            return defaultValue;
        }
        return coerce(name, raw, type);
    }

    // -----------------------------------------------------------------
    // Section 6: Variables — POJO deserialization
    // -----------------------------------------------------------------

    /**
     * Deserializes the full variable map into an instance of the given
     * POJO class (US-055).
     *
     * <p>
     * Requires a {@link VariableConverter} to have been registered on
     * the job (the SDK does this automatically for real jobs; unit tests
     * must supply one via {@link Builder#converter(VariableConverter)}
     * if they want to exercise this method).
     *
     * @throws IllegalStateException if no converter has been registered
     * @throws VariableTypeException if the map cannot be converted
     */
    public <T> T getAs(Class<T> pojoType) {
        Objects.requireNonNull(pojoType, "pojoType must not be null");
        requireConverter();
        try {
            return converter.convert(variables, pojoType);
        } catch (RuntimeException ex) {
            throw new VariableTypeException(
                    /* variableName */ "<root>",
                    /* receivedValue */ variables,
                    /* expectedType */ pojoType,
                    /* handlerName */ null,
                    jobKey.asLong(),
                    "Cannot deserialize variables to " + pojoType.getSimpleName()
                            + " on job " + jobKey.asLong() + ": " + ex.getMessage(),
                    ex);
        }
    }

    // -----------------------------------------------------------------
    // Internal helpers
    // -----------------------------------------------------------------

    private <T> T coerce(String name, Object raw, Class<T> type) {
        // Fast path: exact assignment already OK.
        if (raw != null && type.isInstance(raw)) {
            return type.cast(raw);
        }
        // Delegate cross-type coercion to the registered converter.
        requireConverter();
        try {
            return converter.convertValue(raw, type);
        } catch (RuntimeException ex) {
            throw new VariableTypeException(
                    name,
                    raw,
                    type,
                    /* handlerName */ null,
                    jobKey.asLong(),
                    "Cannot convert variable '" + name + "' to " + type.getSimpleName()
                            + " on job " + jobKey.asLong() + ". Received: "
                            + describeValue(raw),
                    ex);
        }
    }

    private void requireConverter() {
        if (converter == null) {
            throw new IllegalStateException(
                    "No VariableConverter is registered on this Job. Real jobs receive one"
                            + " automatically from the SDK; unit tests must supply one via"
                            + " Job.builder().converter(...).");
        }
    }

    private static String describeValue(Object v) {
        if (v == null) {
            return "null";
        }
        return "'" + v + "' (type: " + v.getClass().getSimpleName() + ")";
    }

    // -----------------------------------------------------------------
    // Object contract
    // -----------------------------------------------------------------

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (!(o instanceof Job))
            return false;
        Job j = (Job) o;
        // Job equality is defined by its identifying key. Two Job objects
        // referring to the same Zeebe job are considered equal, regardless
        // of any auxiliary metadata (which the SDK may enrich lazily).
        return Objects.equals(jobKey, j.jobKey);
    }

    @Override
    public int hashCode() {
        return Objects.hash(jobKey);
    }

    @Override
    public String toString() {
        return "Job[jobKey=" + jobKey
                + ", topic=" + topicName
                + ", processInstanceId=" + processInstanceId
                + ", elementId=" + elementId
                + ", variableCount=" + variables.size()
                + "]";
    }

    // -----------------------------------------------------------------
    // Builder
    // -----------------------------------------------------------------

    /**
     * Fluent builder for {@link Job}. Used internally by the SDK's fetch
     * loop and externally by the test-support module
     * ({@code platform-sdk-test}).
     *
     * <p>
     * Not thread-safe; construct a fresh builder per job.
     */
    public static final class Builder {

        private JobKey jobKey;
        private String topicName;
        private String processInstanceId;
        private String processKey;
        private Integer processVersion;
        private String elementId;
        private String elementName;
        private Long elementInstanceKey;
        private Instant deadline;
        private Integer retryCount;
        private String correlationId;
        private Map<String, Object> variables;
        private VariableConverter converter;

        private Builder() {
        }

        public Builder jobKey(JobKey jobKey) {
            this.jobKey = jobKey;
            return this;
        }

        /** Convenience overload: wraps the raw long into a {@link JobKey}. */
        public Builder jobKey(long jobKey) {
            this.jobKey = JobKey.of(jobKey);
            return this;
        }

        public Builder topicName(String topicName) {
            this.topicName = topicName;
            return this;
        }

        public Builder processInstanceId(String processInstanceId) {
            this.processInstanceId = processInstanceId;
            return this;
        }

        public Builder processKey(String processKey) {
            this.processKey = processKey;
            return this;
        }

        public Builder processVersion(Integer processVersion) {
            this.processVersion = processVersion;
            return this;
        }

        public Builder elementId(String elementId) {
            this.elementId = elementId;
            return this;
        }

        public Builder elementName(String elementName) {
            this.elementName = elementName;
            return this;
        }

        public Builder elementInstanceKey(Long elementInstanceKey) {
            this.elementInstanceKey = elementInstanceKey;
            return this;
        }

        public Builder deadline(Instant deadline) {
            this.deadline = deadline;
            return this;
        }

        public Builder retryCount(Integer retryCount) {
            this.retryCount = retryCount;
            return this;
        }

        public Builder correlationId(String correlationId) {
            this.correlationId = correlationId;
            return this;
        }

        public Builder variables(Map<String, Object> variables) {
            this.variables = variables;
            return this;
        }

        public Builder converter(VariableConverter converter) {
            this.converter = converter;
            return this;
        }

        public Job build() {
            return new Job(this);
        }
    }
}