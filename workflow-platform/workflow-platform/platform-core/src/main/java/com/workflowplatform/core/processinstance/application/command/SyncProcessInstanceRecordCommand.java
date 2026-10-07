package com.workflowplatform.core.processinstance.application.command;

import java.time.Instant;

/**
 * Command đồng bộ lifecycle của process instance (PROCESS element type). environmentId được adapter
 * tra từ shadow DB (không có trong Zeebe record).
 */
public record SyncProcessInstanceRecordCommand(
    Long zeebeProcessInstanceKey, String lifecycleState, Instant occurredAt, long position) {}
