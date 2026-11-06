package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import lombok.RequiredArgsConstructor;
import java.util.Objects;
import org.springframework.stereotype.Component;

/**
 * Router xác định virtual shard của một record.
 */
@Component
@RequiredArgsConstructor
public class PartitionRouter {

    private final PartitionConfig config;

    // Tính vShardId cho một record.
    public int routeToVirtualShard(ZeebeExportedRecord record) {
        Objects.requireNonNull(record, "record");
        long routingKey = extractRoutingKey(record);
        return JumpConsistentHash.hash(routingKey, config.virtualShardCount());
    }

    // Extract routing key — LUÔN ưu tiên {@code processInstanceKey}.
    private long extractRoutingKey(ZeebeExportedRecord record) {
        Long pik = record.processInstanceKey();
        if (pik != null && pik > 0L) {
            return pik;
        }

        Long rk = record.key();
        if (rk != null && rk > 0L) {
            return rk;
        }

        // Fallback cuối cùng — kỳ vọng không bao giờ xảy ra vì record thiếu key đã bị
        // lọc ở IngestService (bước 4: validate routing key).
        return Math.abs((long) record.dedupKey().hashCode());
    }
}