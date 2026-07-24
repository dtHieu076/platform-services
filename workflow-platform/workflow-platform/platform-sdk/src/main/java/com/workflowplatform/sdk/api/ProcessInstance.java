package com.workflowplatform.sdk.api;

import java.time.Instant;
import java.util.Objects;

/**
 * Immutable snapshot of a Process Instance's state, returned by the SDK
 * when starting a new instance (US-072) or fetching an existing one.
 *
 * <p>
 * This class represents the <b>state at the moment the SDK read it</b>.
 * It is NOT a live handle — subsequent status changes on the Platform are
 * not reflected here. To refresh, call the SDK again.
 *
 * <p>
 * Instances are created via {@link #builder()}.
 *
 * <p>
 * <b>Field notes:</b>
 * <ul>
 * <li><b>id</b> — Platform-generated UUID (the primary identifier used in
 * Platform APIs and AdminUI URLs);</li>
 * <li><b>zeebeProcessInstanceKey</b> — the underlying Zeebe long-typed
 * key. Exposed for advanced debugging only; prefer {@code id}
 * for cross-service references;</li>
 * <li><b>businessKey</b> — the arbitrary business identifier stored as
 * a Zeebe variable named {@code businessKey} (BR-012);</li>
 * <li><b>status</b> — one of "running", "suspended", "completed",
 * "terminated", "incident" (matches Platform DB shadow record).</li>
 * </ul>
 */
public final class ProcessInstance {

    private final String id;
    private final Long zeebeProcessInstanceKey;
    private final String processKey;
    private final Integer processVersion;
    private final String businessKey;
    private final String status;
    private final String startedByType;
    private final Instant startTime;

    private ProcessInstance(Builder builder) {
        this.id = builder.id;
        this.zeebeProcessInstanceKey = builder.zeebeProcessInstanceKey;
        this.processKey = builder.processKey;
        this.processVersion = builder.processVersion;
        this.businessKey = builder.businessKey;
        this.status = builder.status;
        this.startedByType = builder.startedByType;
        this.startTime = builder.startTime;
    }

    /** Creates a new builder. */
    public static Builder builder() {
        return new Builder();
    }

    /** Returns the Platform-generated instance id (typically UUID string). */
    public String getId() {
        return id;
    }

    /**
     * Returns the underlying Zeebe process instance key.
     * May be null in test scenarios; non-null when returned by a real
     * Platform response.
     */
    public Long getZeebeProcessInstanceKey() {
        return zeebeProcessInstanceKey;
    }

    /** Returns the BPMN process id (e.g. "order-flow"). */
    public String getProcessKey() {
        return processKey;
    }

    /** Returns the deployed process version, or null if unknown. */
    public Integer getProcessVersion() {
        return processVersion;
    }

    /** Returns the business key, or null if not set. */
    public String getBusinessKey() {
        return businessKey;
    }

    /**
     * Returns the current status: "running", "suspended", "completed",
     * "terminated", or "incident".
     */
    public String getStatus() {
        return status;
    }

    /**
     * Returns the caller type that started this instance:
     * "user", "service", or "external_system".
     */
    public String getStartedByType() {
        return startedByType;
    }

    /** Returns the start timestamp. */
    public Instant getStartTime() {
        return startTime;
    }

    /** Returns true when {@link #getStatus()} is "running". */
    public boolean isRunning() {
        return "running".equals(status);
    }

    /**
     * Returns true when the instance has reached a terminal state
     * ("completed" or "terminated") and can no longer make progress.
     */
    public boolean isEnded() {
        return "completed".equals(status) || "terminated".equals(status);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ProcessInstance)) {
            return false;
        }
        ProcessInstance p = (ProcessInstance) o;
        return Objects.equals(id, p.id)
                && Objects.equals(zeebeProcessInstanceKey, p.zeebeProcessInstanceKey)
                && Objects.equals(processKey, p.processKey)
                && Objects.equals(processVersion, p.processVersion)
                && Objects.equals(businessKey, p.businessKey)
                && Objects.equals(status, p.status)
                && Objects.equals(startedByType, p.startedByType)
                && Objects.equals(startTime, p.startTime);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, zeebeProcessInstanceKey, processKey, processVersion,
                businessKey, status, startedByType, startTime);
    }

    @Override
    public String toString() {
        return "ProcessInstance[id=" + id
                + ", processKey=" + processKey
                + ", version=" + processVersion
                + ", businessKey=" + businessKey
                + ", status=" + status
                + ", startTime=" + startTime
                + "]";
    }

    // -----------------------------------------------------------------
    // Builder
    // -----------------------------------------------------------------

    /**
     * Fluent builder for {@link ProcessInstance}. Not thread-safe; construct
     * a fresh builder per instance.
     */
    public static final class Builder {

        private String id;
        private Long zeebeProcessInstanceKey;
        private String processKey;
        private Integer processVersion;
        private String businessKey;
        private String status;
        private String startedByType;
        private Instant startTime;

        private Builder() {
        }

        public Builder id(String id) {
            this.id = id;
            return this;
        }

        public Builder zeebeProcessInstanceKey(Long key) {
            this.zeebeProcessInstanceKey = key;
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

        public Builder businessKey(String businessKey) {
            this.businessKey = businessKey;
            return this;
        }

        public Builder status(String status) {
            this.status = status;
            return this;
        }

        public Builder startedByType(String startedByType) {
            this.startedByType = startedByType;
            return this;
        }

        public Builder startTime(Instant startTime) {
            this.startTime = startTime;
            return this;
        }

        /**
         * Builds an immutable {@link ProcessInstance}.
         *
         * @throws IllegalStateException if {@code id} is null (mandatory
         *                               identifier)
         */
        public ProcessInstance build() {
            if (id == null) {
                throw new IllegalStateException("ProcessInstance.id is required");
            }
            return new ProcessInstance(this);
        }
    }
}