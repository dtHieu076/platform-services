package com.workflowplatform.core.backgroundjob.application.result;

import java.time.Instant;
import java.util.*;

public record BackgroundJobDetails(
    UUID id,
    String jobType,
    String status,
    int matchedCount,
    int affectedCount,
    int failedCount,
    double progress,
    String errorMessage,
    Instant createdAt,
    Instant startedAt,
    Instant completedAt,
    Map<String, Object> result
) {}
