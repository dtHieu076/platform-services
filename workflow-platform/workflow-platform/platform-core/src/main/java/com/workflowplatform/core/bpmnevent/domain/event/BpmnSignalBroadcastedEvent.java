package com.workflowplatform.core.bpmnevent.domain.event;

import java.time.Instant;
import java.util.UUID;

public record BpmnSignalBroadcastedEvent(
    UUID environmentId, String signalName, Long signalKey, Instant occurredAt) {}
