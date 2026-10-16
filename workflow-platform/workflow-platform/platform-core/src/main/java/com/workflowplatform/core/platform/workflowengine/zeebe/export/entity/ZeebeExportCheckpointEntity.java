package com.workflowplatform.core.platform.workflowengine.zeebe.export.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name = "zeebe_export_checkpoints")
@IdClass(ZeebeExportCheckpointEntity.Id.class)
@Getter
@Setter
@NoArgsConstructor
public class ZeebeExportCheckpointEntity {

  @jakarta.persistence.Id
  @Column(name = "partition_id", nullable = false)
  private Integer partitionId;

  @jakarta.persistence.Id
  @Column(name = "virtual_shard_id", nullable = false)
  private Integer virtualShardId;

  @Column(name = "last_wal_sequence", nullable = false)
  private long lastWalSequence;

  @Column(name = "last_processed_at", nullable = false)
  private Instant lastProcessedAt;

  @Column(name = "consumer_instance_id", nullable = false, length = 255)
  private String consumerInstanceId;

  @UpdateTimestamp
  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  // ============================================================
  // FACTORY
  // ============================================================

  public static ZeebeExportCheckpointEntity create(
      int partitionId,
      int virtualShardId,
      long lastWalSequence,
      Instant lastProcessedAt,
      String consumerInstanceId) {
    Objects.requireNonNull(lastProcessedAt, "lastProcessedAt");
    Objects.requireNonNull(consumerInstanceId, "consumerInstanceId");

    ZeebeExportCheckpointEntity e = new ZeebeExportCheckpointEntity();
    e.setPartitionId(partitionId);
    e.setVirtualShardId(virtualShardId);
    e.setLastWalSequence(lastWalSequence);
    e.setLastProcessedAt(lastProcessedAt);
    e.setConsumerInstanceId(consumerInstanceId);
    return e;
  }

  // ============================================================
  // BUSINESS
  // ============================================================

  public void advance(long newSequence, Instant at, String consumerInstanceId) {
    if (newSequence > this.lastWalSequence) {
      this.lastWalSequence = newSequence;
    }
    this.lastProcessedAt = at;
    this.consumerInstanceId = consumerInstanceId;
  }

  // ============================================================
  // COMPOSITE KEY
  // ============================================================

  /** Composite key (partition_id, virtual_shard_id). */
  public static class Id implements Serializable {

    private Integer partitionId;
    private Integer virtualShardId;

    public Id() {}

    public Id(Integer partitionId, Integer virtualShardId) {
      this.partitionId = partitionId;
      this.virtualShardId = virtualShardId;
    }

    @Override
    public boolean equals(Object o) {
      if (this == o) return true;
      if (!(o instanceof Id id)) return false;
      return Objects.equals(partitionId, id.partitionId)
          && Objects.equals(virtualShardId, id.virtualShardId);
    }

    @Override
    public int hashCode() {
      return Objects.hash(partitionId, virtualShardId);
    }
  }
}
