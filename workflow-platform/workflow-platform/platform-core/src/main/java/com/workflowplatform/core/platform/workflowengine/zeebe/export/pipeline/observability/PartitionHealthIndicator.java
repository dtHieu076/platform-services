package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.observability;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.recovery.CheckpointService;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.WriteAheadLog;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * Health indicator cho Zeebe Export Pipeline.
 *
 * <p>Status:
 *
 * <ul>
 *   <li>UP — WAL durable lag &lt; 1000 record và tất cả partition có checkpoint.
 *   <li>DEGRADED — WAL lag lớn nhưng vẫn dưới ngưỡng critical.
 *   <li>DOWN — WAL lag &gt; 100k record.
 * </ul>
 */
@Component("zeebeExportPipeline")
public class PartitionHealthIndicator implements HealthIndicator {

  private static final long WARN_LAG = 1_000L;
  private static final long CRITICAL_LAG = 100_000L;

  private final WriteAheadLog wal;
  private final CheckpointService checkpointService;

  public PartitionHealthIndicator(WriteAheadLog wal, CheckpointService checkpointService) {
    this.wal = wal;
    this.checkpointService = checkpointService;
  }

  @Override
  public Health health() {
    long durableLag = wal.lastAppendedSequence() - wal.lastDurableSequence();
    long maxCheckpointLag = computeMaxCheckpointLag();

    Map<String, Object> details = new LinkedHashMap<>();
    details.put("wal.lastAppendedSequence", wal.lastAppendedSequence());
    details.put("wal.lastDurableSequence", wal.lastDurableSequence());
    details.put("wal.durableLag", durableLag);
    details.put("checkpoint.partitionCount", checkpointService.snapshot().size());
    details.put("checkpoint.maxLag", maxCheckpointLag);

    if (durableLag > CRITICAL_LAG || maxCheckpointLag > CRITICAL_LAG) {
      return Health.down().withDetails(details).build();
    }
    if (durableLag > WARN_LAG || maxCheckpointLag > WARN_LAG) {
      return Health.status("DEGRADED").withDetails(details).build();
    }
    return Health.up().withDetails(details).build();
  }

  private long computeMaxCheckpointLag() {
    long last = wal.lastAppendedSequence();
    return checkpointService.snapshot().values().stream()
        .mapToLong(cp -> last - cp.lastWalSequence())
        .max()
        .orElse(0L);
  }
}
