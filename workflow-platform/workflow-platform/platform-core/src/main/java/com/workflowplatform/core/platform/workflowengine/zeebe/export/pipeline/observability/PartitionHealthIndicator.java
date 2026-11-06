package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.observability;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition.PartitionConfig;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state.PShardStateStoreRegistry;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.WriteAheadLog;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.impl.ShardedWriteAheadLog;

import lombok.RequiredArgsConstructor;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.data.convert.ReadingConverter;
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
@RequiredArgsConstructor
public class PartitionHealthIndicator implements HealthIndicator {

    private static final long WARN_LAG = 1_000L;
    private static final long CRITICAL_LAG = 100_000L;

    private final ShardedWriteAheadLog wal;
    private final PShardStateStoreRegistry stateStores;
    private final PartitionConfig partitionConfig;

    @Override
    public Health health() {
        long durableLag = wal.maxLastAppendedSequence() - wal.maxLastDurableSequence();
        long last = wal.maxLastAppendedSequence();

        int checkpointCount = 0;
        long maxCheckpointLag = 0L;
        for (int p = 0; p < partitionConfig.physicalShardCount(); p++) {
            for (long seq : stateStores.get(p).allCheckpoints().values()) {
                checkpointCount++;
                long lag = last - seq;
                if (lag > maxCheckpointLag)
                    maxCheckpointLag = lag;
            }
        }

        Map<String, Object> details = new LinkedHashMap<>();
        details.put("wal.lastAppendedSequence", wal.maxLastAppendedSequence());
        details.put("wal.lastDurableSequence", wal.maxLastDurableSequence());
        details.put("wal.durableLag", durableLag);
        details.put("checkpoint.partitionCount", checkpointCount);
        details.put("checkpoint.maxLag", maxCheckpointLag);

        if (durableLag > CRITICAL_LAG || maxCheckpointLag > CRITICAL_LAG) {
            return Health.down().withDetails(details).build();
        }
        if (durableLag > WARN_LAG || maxCheckpointLag > WARN_LAG) {
            return Health.status("DEGRADED").withDetails(details).build();
        }
        return Health.up().withDetails(details).build();
    }
}
