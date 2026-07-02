package com.yourplatform.core.infrastructure.sync;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.OffsetDateTime;

@Service
@RequiredArgsConstructor
public class SyncCheckpointService {

    private final SyncCheckpointRepository checkpointRepository;

    @Transactional
    public void saveCheckpoint(int partitionId, long position) {
        SyncCheckpointEntity checkpoint = checkpointRepository.findByPartitionId(partitionId)
                .orElseGet(() -> {
                    SyncCheckpointEntity entity = new SyncCheckpointEntity();
                    entity.setPartitionId(partitionId);
                    entity.setConsumerInstance("platform-core-sync-node-1");
                    return entity;
                });

        checkpoint.setLastRecordPosition(position);
        checkpoint.setLastProcessedAt(OffsetDateTime.now());
        checkpointRepository.save(checkpoint);
    }
}