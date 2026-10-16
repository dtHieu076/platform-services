package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.recovery;

import java.time.Instant;
import java.util.Objects;

/** Checkpoint của một virtual shard trong một physical shard. */
public record PartitionCheckpoint(
    int partitionId,
    int virtualShardId,
    long lastWalSequence,
    Instant lastProcessedAt,
    String consumerInstanceId) {

  public PartitionCheckpoint {
    Objects.requireNonNull(lastProcessedAt, "lastProcessedAt");
    Objects.requireNonNull(consumerInstanceId, "consumerInstanceId");
    if (partitionId < 0) {
      throw new IllegalArgumentException("partitionId must be non-negative");
    }
    if (virtualShardId < 0) {
      throw new IllegalArgumentException("virtualShardId must be non-negative");
    }
    if (lastWalSequence < 0) {
      throw new IllegalArgumentException("lastWalSequence must be non-negative");
    }
  }

  public static PartitionCheckpoint initial(
      int partitionId, int virtualShardId, String consumerInstanceId) {
    return new PartitionCheckpoint(
        partitionId, virtualShardId, 0L, Instant.now(), consumerInstanceId);
  }
}
