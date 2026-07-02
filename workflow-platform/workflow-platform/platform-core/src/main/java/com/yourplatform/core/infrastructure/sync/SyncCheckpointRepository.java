package com.yourplatform.core.infrastructure.sync;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

/**
 * Repository for the sync_checkpoints table (DB spec section 3.12).
 */
public interface SyncCheckpointRepository extends JpaRepository<SyncCheckpointEntity, Integer> {

    // Thay đổi truy vấn HQL cũ thành Native SQL Query bằng cách thêm nativeQuery =
    // true
    @Query(value = "SELECT CAST(MAX(EXTRACT(EPOCH FROM (CURRENT_TIMESTAMP - last_processed_at))) AS BIGINT) FROM sync_checkpoints", nativeQuery = true)
    Long computeMaxLagSeconds();

    Optional<SyncCheckpointEntity> findByPartitionId(Integer partitionId);
}