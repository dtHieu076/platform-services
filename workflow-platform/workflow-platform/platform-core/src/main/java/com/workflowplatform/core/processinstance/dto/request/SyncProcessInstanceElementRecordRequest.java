package com.workflowplatform.core.processinstance.dto.request;

import java.time.Instant;
import java.util.UUID;

public record SyncProcessInstanceElementRecordRequest(
    UUID processInstanceId,
    Long elementInstanceKey,
    String elementId,
    String elementName,
    String elementType,
    String lifecycleState,
    Instant occurredAt,
    long position) {}
