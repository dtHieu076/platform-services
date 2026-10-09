package com.workflowplatform.core.bpmnevent.domain.event;

import java.time.Instant;
import java.util.UUID;

public record BpmnMessagePublishedEvent(
    UUID environmentId, String messageName, Long messageKey, Instant occurredAt) {}
