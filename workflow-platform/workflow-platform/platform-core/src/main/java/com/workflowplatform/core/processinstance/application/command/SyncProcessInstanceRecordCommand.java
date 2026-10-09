package com.workflowplatform.core.processinstance.application.command;

import java.time.Instant;

public record SyncProcessInstanceRecordCommand(
    Long zeebeProcessInstanceKey, String lifecycleState, Instant occurredAt, long position) {}
