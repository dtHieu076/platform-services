package com.yourplatform.core.infrastructure.sync;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

/**
 * Repository for the sync_checkpoints table (DB spec section 3.12). Exposed
 * here (rather than duplicated in "dashboard") so the lag computation used
 * by UC-53 and the Sync Consumer itself share a single query definition.
 */
public interface SyncCheckpointRepository extends JpaRepository<SyncCheckpointEntity, Integer> {

    @Query("SELECT MAX(EXTRACT(EPOCH FROM (CURRENT_TIMESTAMP - c.lastProcessedAt))) FROM SyncCheckpointEntity c")
    Long computeMaxLagSeconds();

    Optional<SyncCheckpointEntity> findByPartitionId(Integer partitionId);
}
