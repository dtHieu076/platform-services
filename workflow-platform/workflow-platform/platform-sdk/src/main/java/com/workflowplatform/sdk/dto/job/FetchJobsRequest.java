package com.workflowplatform.sdk.dto.job;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/**
 * Query parameters for {@code GET /api/v1/sdk/jobs/fetch} (US-044).
 *
 * <p>
 * Unlike other DTOs in this package, this object is NOT serialized as
 * a JSON body. The SDK's request builder converts it into URL query
 * parameters (multiple {@code topicNames} become repeated
 * {@code topicNames=A&topicNames=B} entries).
 *
 * <p>
 * {@link #getLongPollMs()} controls Zeebe-style long polling: when no
 * jobs are immediately available, the request stays open server-side for
 * up to that many milliseconds. Zero (or null) means "return immediately".
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class FetchJobsRequest {

    private String workerId;
    private List<String> topicNames;
    private Integer maxJobs;
    private Integer jobTimeoutMs;
    private Integer longPollMs;

    public FetchJobsRequest() {
    }

    public FetchJobsRequest(String workerId, List<String> topicNames, Integer maxJobs,
            Integer jobTimeoutMs, Integer longPollMs) {
        this.workerId = workerId;
        this.topicNames = topicNames;
        this.maxJobs = maxJobs;
        this.jobTimeoutMs = jobTimeoutMs;
        this.longPollMs = longPollMs;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private String workerId;
        private List<String> topicNames;
        private Integer maxJobs;
        private Integer jobTimeoutMs;
        private Integer longPollMs;

        public Builder workerId(String v) {
            this.workerId = v;
            return this;
        }

        public Builder topicNames(List<String> v) {
            this.topicNames = v;
            return this;
        }

        public Builder maxJobs(Integer v) {
            this.maxJobs = v;
            return this;
        }

        public Builder jobTimeoutMs(Integer v) {
            this.jobTimeoutMs = v;
            return this;
        }

        public Builder longPollMs(Integer v) {
            this.longPollMs = v;
            return this;
        }

        public FetchJobsRequest build() {
            return new FetchJobsRequest(workerId, topicNames, maxJobs, jobTimeoutMs, longPollMs);
        }
    }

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

    public Integer getLongPollMs() {
        return longPollMs;
    }

    public void setLongPollMs(Integer longPollMs) {
        this.longPollMs = longPollMs;
    }
}