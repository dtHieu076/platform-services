package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.batch;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public record BatchContext(
    int physicalShardId,
    long firstSequence,
    long lastSequence,
    int recordCount,
    List<ZeebeExportedRecord> records,
    Map<Long, Integer> sequenceToVShard,
    Instant startedAt,
    Instant accumulatedAt) {

  public BatchContext {
    Objects.requireNonNull(records, "records");
    Objects.requireNonNull(sequenceToVShard, "sequenceToVShard");
    Objects.requireNonNull(startedAt, "startedAt");
    Objects.requireNonNull(accumulatedAt, "accumulatedAt");
    records = List.copyOf(records);
    sequenceToVShard = Map.copyOf(sequenceToVShard);
    if (recordCount != records.size()) {
      throw new IllegalArgumentException(
          "recordCount mismatch: declared=" + recordCount + " actual=" + records.size());
    }
    if (recordCount > 0 && lastSequence < firstSequence) {
      throw new IllegalArgumentException(
          "invalid sequence range: [" + firstSequence + ", " + lastSequence + "]");
    }
  }

  public static BatchContext of(
      int pShardId, List<ZeebeExportedRecord> records, Map<Long, Integer> sequenceToVShard) {
    if (records.isEmpty()) {
      throw new IllegalArgumentException("cannot build BatchContext from empty records");
    }
    long first = records.stream().mapToLong(ZeebeExportedRecord::walSequence).min().orElseThrow();
    long last = records.stream().mapToLong(ZeebeExportedRecord::walSequence).max().orElseThrow();
    Instant now = Instant.now();
    return new BatchContext(
        pShardId, first, last, records.size(), records, sequenceToVShard, now, now);
  }

  public Duration totalLatency() {
    return Duration.between(startedAt, Instant.now());
  }

  public Duration accumulationLatency() {
    return Duration.between(startedAt, accumulatedAt);
  }
}
