package com.workflowplatform.core.processinstance.domain.model;

import com.workflowplatform.core.processinstance.domain.valueobject.*;
import java.time.Instant;
import java.util.UUID;

public record InstanceTokenMove(UUID id, ProcessInstanceId processInstanceId, ElementInstanceKey fromElementInstanceKey, ElementId fromElementId, ElementId toElementId, ManualOperationReason reason, UUID movedBy, Instant movedAt) {}
