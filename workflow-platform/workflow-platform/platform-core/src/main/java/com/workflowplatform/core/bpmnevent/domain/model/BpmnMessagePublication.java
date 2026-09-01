package com.workflowplatform.core.bpmnevent.domain.model;

import com.workflowplatform.core.bpmnevent.domain.valueobject.BpmnEventVariables;
import com.workflowplatform.core.bpmnevent.domain.valueobject.CorrelationKey;
import com.workflowplatform.core.bpmnevent.domain.valueobject.MessageId;
import com.workflowplatform.core.bpmnevent.domain.valueobject.MessageName;
import com.workflowplatform.core.bpmnevent.domain.valueobject.MessageTtl;
import java.util.UUID;

public record BpmnMessagePublication(
        UUID environmentId,
        MessageName name,
        CorrelationKey correlationKey,
        MessageId messageId,
        MessageTtl ttl,
        BpmnEventVariables variables) {
}
