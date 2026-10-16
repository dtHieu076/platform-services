package com.workflowplatform.core.platform.workflowengine.zeebe.export.dto.response;

import java.time.Instant;

/**
 * Response cho endpoint thống kê pipeline. Schema mới — dựa trên WAL + partition + backpressure.
 */
public record ZeebeExportQueueStatsResponse(
    long walLastAppendedSequence,
    long walLastDurableSequence,
    long walDurableLag,
    long inflightRecords,
    long maxInflightRecords,
    int virtualShardCount,
    int physicalShardCount,
    int batchSize,
    long batchLingerMs,
    int checkpointCount,
    long unresolvedDeadLetters,
    String status,
    Instant sampledAt) {

  public static final String STATUS_HEALTHY = "healthy";
  public static final String STATUS_WARNING = "warning";
  public static final String STATUS_CRITICAL = "critical";
}
