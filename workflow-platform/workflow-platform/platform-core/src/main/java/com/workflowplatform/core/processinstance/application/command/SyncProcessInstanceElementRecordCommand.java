package com.workflowplatform.core.processinstance.application.command;

import java.time.Instant;
import java.util.UUID;

public record SyncProcessInstanceElementRecordCommand(
    UUID processInstanceId,
    Long elementInstanceKey,
    String elementId,
    String elementName,
    String elementType,
    String lifecycleState,
    Instant occurredAt,
    long position) {}
