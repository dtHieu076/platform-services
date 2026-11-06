package com.workflowplatform.sdk.worker.context;

import java.time.Instant;

public record JobLogEntry(
    Instant occurredAt,
    String level,
    String loggerName,
    String message,
    String throwableClass,
    String throwableMessage) {}
