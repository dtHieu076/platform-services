package com.workflowplatform.core.platform.eventing.outbox.entity;

public enum OutboxStatus {
    PENDING,
    PUBLISHED,
    DEAD_LETTER
}
