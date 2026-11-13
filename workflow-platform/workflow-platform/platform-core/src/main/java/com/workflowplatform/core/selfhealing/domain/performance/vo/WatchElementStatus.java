package com.workflowplatform.core.selfhealing.domain.performance.vo;

import com.workflowplatform.core.selfhealing.domain.performance.enums.ElementWatchStatus;
import java.time.Instant;
import java.util.UUID;

public record WatchElementStatus(
    UUID processDefinitionId,
    String processKey,
    String processName,
    String elementId,
    String elementName,
    String jobType,
    ElementWatchStatus status,
    long bucketCount,
    Instant learningSince,
    Instant lastBucketAt,
    UUID currentInsightId,
    Instant lastInsightAt,
    /** Số giờ cần thêm để hết LEARNING (0 nếu đã OK/ANOMALY/STALE). */
    long hoursToReady,
    /** Số bucket cần thêm (song song, để debug/internal). */
    long bucketsToReady) {}
