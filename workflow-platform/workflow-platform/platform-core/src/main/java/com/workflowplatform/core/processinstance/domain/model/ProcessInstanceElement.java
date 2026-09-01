package com.workflowplatform.core.processinstance.domain.model;

import com.workflowplatform.core.processinstance.domain.valueobject.*;
import java.time.Instant;
import java.util.UUID;

public record ProcessInstanceElement(UUID id, ProcessInstanceId processInstanceId, ElementInstanceKey elementInstanceKey, ElementId elementId, ElementName elementName, ElementType elementType, String state, Instant activatedAt, Instant completedAt) {}
