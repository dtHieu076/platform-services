package com.workflowplatform.core.processinstance.dto.request;

import java.time.Instant;

public record SyncProcessInstanceRecordRequest(
    Long zeebeProcessInstanceKey, String lifecycleState, Instant occurredAt, long position) {}
