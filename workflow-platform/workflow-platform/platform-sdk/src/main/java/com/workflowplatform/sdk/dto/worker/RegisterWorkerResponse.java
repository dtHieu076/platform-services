package com.workflowplatform.sdk.dto.worker;

import java.time.Instant;
import java.util.List;

/**
 * Response body for {@code POST /api/v1/sdk/workers/register} (US-043).
 *
 * <p>
 * Reports which of the requested topics were granted or rejected,
 * along with the platform-side timestamp of successful registration.
 */
public class RegisterWorkerResponse {

    private String workerId;
    private String serviceId;
    private String serviceName;
    private List<String> grantedTopics;
    private List<RejectedTopic> rejectedTopics;
    private Instant registeredAt;

    public RegisterWorkerResponse() {
    }

    public String getWorkerId() {
        return workerId;
    }

    public void setWorkerId(String workerId) {
        this.workerId = workerId;
    }

    public String getServiceId() {
        return serviceId;
    }

    public void setServiceId(String serviceId) {
        this.serviceId = serviceId;
    }

    public String getServiceName() {
        return serviceName;
    }

    public void setServiceName(String serviceName) {
        this.serviceName = serviceName;
    }

    public List<String> getGrantedTopics() {
        return grantedTopics;
    }

    public void setGrantedTopics(List<String> grantedTopics) {
        this.grantedTopics = grantedTopics;
    }

    public List<RejectedTopic> getRejectedTopics() {
        return rejectedTopics;
    }

    public void setRejectedTopics(List<RejectedTopic> rejectedTopics) {
        this.rejectedTopics = rejectedTopics;
    }

    public Instant getRegisteredAt() {
        return registeredAt;
    }

    public void setRegisteredAt(Instant registeredAt) {
        this.registeredAt = registeredAt;
    }

    /**
     * Inner class describing a topic that could not be granted, with a
     * human-readable reason for the operator.
     */
    public static class RejectedTopic {
        private String topicName;
        private String reason;

        public RejectedTopic() {
        }

        public RejectedTopic(String topicName, String reason) {
            this.topicName = topicName;
            this.reason = reason;
        }

        public String getTopicName() {
            return topicName;
        }

        public void setTopicName(String topicName) {
            this.topicName = topicName;
        }

        public String getReason() {
            return reason;
        }

        public void setReason(String reason) {
            this.reason = reason;
        }
    }
}