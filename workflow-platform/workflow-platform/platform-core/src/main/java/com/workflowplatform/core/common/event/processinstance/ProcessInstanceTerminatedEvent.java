package com.workflowplatform.core.common.event.processinstance;

import com.workflowplatform.core.common.event.DomainEvent;
import java.util.UUID;

public class ProcessInstanceTerminatedEvent extends DomainEvent {

    private final UUID processInstanceId;
    private final String reason;

    public ProcessInstanceTerminatedEvent(UUID environmentId, UUID processInstanceId, String reason) {
        super("instance.terminated", environmentId);
        this.processInstanceId = processInstanceId;
        this.reason = reason;
    }

    public UUID getProcessInstanceId() {
        return processInstanceId;
    }

    public String getReason() {
        return reason;
    }
}
