package com.yourplatform.core.infrastructure.sync;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;

import java.time.OffsetDateTime;

/** JPA entity mirroring the sync_checkpoints table (DB spec section 3.12). */
@Data
@Entity
@Table(name = "sync_checkpoints")
public class SyncCheckpointEntity {

    @Id
    private Integer partitionId;

    private Long lastRecordPosition;
    private OffsetDateTime lastProcessedAt;
    private String consumerInstance;
}
