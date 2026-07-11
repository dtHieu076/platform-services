package com.yourplatform.sdk.model.response;

import java.time.Instant;
import java.util.List;

public class RegisterWorkerResponse {
    private String workerId;
    private String serviceId;
    private String serviceName;
    private List<String> grantedTopics;
    private List<String> rejectedTopics;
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

    public List<String> getRejectedTopics() {
        return rejectedTopics;
    }

    public void setRejectedTopics(List<String> rejectedTopics) {
        this.rejectedTopics = rejectedTopics;
    }

    public Instant getRegisteredAt() {
        return registeredAt;
    }

    public void setRegisteredAt(Instant registeredAt) {
        this.registeredAt = registeredAt;
    }
}
