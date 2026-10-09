package com.workflowplatform.core.bpmnevent.domain.model;

import com.workflowplatform.core.bpmnevent.domain.valueobject.BpmnEventVariables;
import com.workflowplatform.core.bpmnevent.domain.valueobject.SignalName;
import java.util.UUID;

public record BpmnSignalBroadcast(
    UUID environmentId, SignalName name, BpmnEventVariables variables) {}
