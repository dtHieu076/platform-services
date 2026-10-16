package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.batch;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * State bất biến của một batch đang xử lý.
 *
 * <p>Chứa đủ metadata để checkpoint và dead-letter nếu cần.
 */
public record BatchContext(
    int physicalShardId,
    long firstSequence,
    long lastSequence,
    int recordCount,
    List<ZeebeExportedRecord> records,
    Instant startedAt,
    Instant accumulatedAt) {

  public BatchContext {
    Objects.requireNonNull(records, "records");
    Objects.requireNonNull(startedAt, "startedAt");
    Objects.requireNonNull(accumulatedAt, "accumulatedAt");
    records = List.copyOf(records);
    if (recordCount != records.size()) {
      throw new IllegalArgumentException(
          "recordCount mismatch: declared=" + recordCount + " actual=" + records.size());
    }
    if (recordCount > 0 && lastSequence < firstSequence) {
      throw new IllegalArgumentException(
          "invalid sequence range: [" + firstSequence + ", " + lastSequence + "]");
    }
  }

  public static BatchContext of(int pShardId, List<ZeebeExportedRecord> records) {
    if (records.isEmpty()) {
      throw new IllegalArgumentException("cannot build BatchContext from empty records");
    }
    // min/max thực sự thay vì tin vào thứ tự
    long first = records.stream().mapToLong(ZeebeExportedRecord::walSequence).min().orElseThrow();
    long last = records.stream().mapToLong(ZeebeExportedRecord::walSequence).max().orElseThrow();
    Instant now = Instant.now();
    return new BatchContext(pShardId, first, last, records.size(), records, now, now);
  }

  public Duration totalLatency() {
    return Duration.between(startedAt, Instant.now());
  }

  public Duration accumulationLatency() {
    return Duration.between(startedAt, accumulatedAt);
  }
}
