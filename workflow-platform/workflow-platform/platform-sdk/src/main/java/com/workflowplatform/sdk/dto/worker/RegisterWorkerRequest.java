package com.workflowplatform.sdk.dto.worker;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;
import java.util.Map;

/**
 * Request body for {@code POST /api/v1/sdk/workers/register} (US-043).
 *
 * <p>
 * Registers a worker instance to listen for jobs on a set of topics.
 * The Platform validates each topic against
 * {@code service_topic_permissions} and returns which topics were granted
 * versus rejected.
 *
 * <p>
 * <b>Metadata (Vòng 8 Lượt 1):</b> {@link #getMetadata()} carries
 * arbitrary key-value pairs used by the Platform's observability
 * endpoints to identify the running pod/instance. Typical fields:
 * <ul>
 * <li>{@code serviceName} — the logical service name</li>
 * <li>{@code podName} — hostname / K8s pod name</li>
 * <li>{@code version} — service version tag</li>
 * <li>{@code zone} — deployment zone / region</li>
 * <li>{@code startedAt} — process start timestamp (ISO-8601)</li>
 * <li>{@code sdkVersion} — the SDK version in use</li>
 * </ul>
 *
 * <p>
 * Backward compatibility: the field is optional; older SDKs that
 * don't set it still register successfully.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class RegisterWorkerRequest {

    private String workerId;
    private List<String> topicNames;
    private Integer maxJobs;
    private Integer jobTimeoutMs;
    private Map<String, Object> metadata;

    public RegisterWorkerRequest() {
    }

    public RegisterWorkerRequest(String workerId, List<String> topicNames,
            Integer maxJobs, Integer jobTimeoutMs) {
        this(workerId, topicNames, maxJobs, jobTimeoutMs, null);
    }

    public RegisterWorkerRequest(String workerId, List<String> topicNames,
            Integer maxJobs, Integer jobTimeoutMs,
            Map<String, Object> metadata) {
        this.workerId = workerId;
        this.topicNames = topicNames;
        this.maxJobs = maxJobs;
        this.jobTimeoutMs = jobTimeoutMs;
        this.metadata = metadata;
    }

    // -------- Builder --------

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private String workerId;
        private List<String> topicNames;
        private Integer maxJobs;
        private Integer jobTimeoutMs;
        private Map<String, Object> metadata;

        public Builder workerId(String workerId) {
            this.workerId = workerId;
            return this;
        }

        public Builder topicNames(List<String> topicNames) {
            this.topicNames = topicNames;
            return this;
        }

        public Builder maxJobs(Integer maxJobs) {
            this.maxJobs = maxJobs;
            return this;
        }

        public Builder jobTimeoutMs(Integer jobTimeoutMs) {
            this.jobTimeoutMs = jobTimeoutMs;
            return this;
        }

        public Builder metadata(Map<String, Object> metadata) {
            this.metadata = metadata;
            return this;
        }

        public RegisterWorkerRequest build() {
            return new RegisterWorkerRequest(workerId, topicNames, maxJobs, jobTimeoutMs, metadata);
        }
    }

    // -------- Getters / Setters --------

    public String getWorkerId() {
        return workerId;
    }

    public void setWorkerId(String workerId) {
        this.workerId = workerId;
    }

    public List<String> getTopicNames() {
        return topicNames;
    }

    public void setTopicNames(List<String> topicNames) {
        this.topicNames = topicNames;
    }

    public Integer getMaxJobs() {
        return maxJobs;
    }

    public void setMaxJobs(Integer maxJobs) {
        this.maxJobs = maxJobs;
    }

    public Integer getJobTimeoutMs() {
        return jobTimeoutMs;
    }

    public void setJobTimeoutMs(Integer jobTimeoutMs) {
        this.jobTimeoutMs = jobTimeoutMs;
    }

    public Map<String, Object> getMetadata() {
        return metadata;
    }

    public void setMetadata(Map<String, Object> metadata) {
        this.metadata = metadata;
    }
}