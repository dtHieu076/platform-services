package com.workflowplatform.core.common.event.processinstance;

import com.workflowplatform.core.common.event.DomainEvent;
import java.util.UUID;

public class ProcessInstanceStartedEvent extends DomainEvent {

    private final UUID processInstanceId;
    private final String processKey;
    private final String businessKey;

    public ProcessInstanceStartedEvent(UUID environmentId, UUID processInstanceId, String processKey, String businessKey) {
        super("instance.started", environmentId);
        this.processInstanceId = processInstanceId;
        this.processKey = processKey;
        this.businessKey = businessKey;
    }

    public UUID getProcessInstanceId() {
        return processInstanceId;
    }

    public String getProcessKey() {
        return processKey;
    }

    public String getBusinessKey() {
        return businessKey;
    }
}
