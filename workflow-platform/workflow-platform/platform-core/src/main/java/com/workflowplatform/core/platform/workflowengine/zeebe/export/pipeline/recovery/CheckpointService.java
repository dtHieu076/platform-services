package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.recovery;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportCheckpointEntity;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.repository.ZeebeExportCheckpointRepository;
import com.workflowplatform.core.shared.port.ClockPort;
import jakarta.annotation.PostConstruct;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Quản lý checkpoint per (physical shard, virtual shard).
 *
 * <p><b>Cơ chế:</b>
 *
 * <ul>
 *   <li>Load toàn bộ checkpoint lúc startup vào bộ nhớ, key = "pShardId:vShardId".
 *   <li>{@code advance(pShardId, vShardId, sequence)} cập nhật DB (upsert) và cache.
 *   <li>Được gọi trong transaction của apply record — đảm bảo atomic.
 * </ul>
 *
 * <p><b>Crash safety:</b> advance nằm trong transaction của apply, khi crash: hoặc cả hai commit,
 * hoặc cả hai rollback. Không có trạng thái nửa vời.
 */
@Service
public class CheckpointService {

  private static final Logger LOG = LoggerFactory.getLogger(CheckpointService.class);

  private final ZeebeExportCheckpointRepository repository;
  private final ClockPort clock;
  private final String consumerInstanceId;

  /** Key = "pShardId:vShardId". */
  private final Map<String, PartitionCheckpoint> cache = new ConcurrentHashMap<>();

  public CheckpointService(ZeebeExportCheckpointRepository repository, ClockPort clock) {
    this.repository = repository;
    this.clock = clock;
    this.consumerInstanceId = "consumer-" + UUID.randomUUID();
  }

  // ============================================================
  // LIFECYCLE
  // ============================================================

  @PostConstruct
  @Transactional(readOnly = true)
  public void loadFromDb() {
    List<ZeebeExportCheckpointEntity> rows = repository.findAllByOrderByPartitionIdAsc();
    for (ZeebeExportCheckpointEntity e : rows) {
      String key = cacheKey(e.getPartitionId(), e.getVirtualShardId());
      cache.put(
          key,
          new PartitionCheckpoint(
              e.getPartitionId(),
              e.getVirtualShardId(),
              e.getLastWalSequence(),
              e.getLastProcessedAt(),
              e.getConsumerInstanceId()));
    }
    LOG.info("checkpoints_loaded_from_db count={}", rows.size());
  }

  // ============================================================
  // ADVANCE
  // ============================================================

  /**
   * Advance checkpoint cho một vShard cụ thể trong pShard.
   *
   * @param partitionId pShard id
   * @param virtualShardId vShard id
   * @param sequence sequence lớn nhất đã xử lý thành công cho vShard này
   */
  @Transactional
  public void advance(int partitionId, int virtualShardId, long sequence) {
    Instant now = clock.now();
    String key = cacheKey(partitionId, virtualShardId);

    ZeebeExportCheckpointEntity existing =
        repository.findByPartitionIdAndVirtualShardId(partitionId, virtualShardId).orElse(null);

    ZeebeExportCheckpointEntity entity;
    if (existing == null) {
      entity =
          ZeebeExportCheckpointEntity.create(
              partitionId, virtualShardId, sequence, now, consumerInstanceId);
    } else {
      if (sequence <= existing.getLastWalSequence()) {
        return; // không lùi checkpoint
      }
      existing.advance(sequence, now, consumerInstanceId);
      entity = existing;
    }
    repository.save(entity);

    cache.put(
        key,
        new PartitionCheckpoint(partitionId, virtualShardId, sequence, now, consumerInstanceId));
  }

  // ============================================================
  // QUERY
  // ============================================================

  public Optional<PartitionCheckpoint> find(int partitionId, int virtualShardId) {
    return Optional.ofNullable(cache.get(cacheKey(partitionId, virtualShardId)));
  }

  public long lastSequenceFor(int partitionId, int virtualShardId) {
    PartitionCheckpoint cp = cache.get(cacheKey(partitionId, virtualShardId));
    return cp == null ? 0L : cp.lastWalSequence();
  }

  /** Snapshot toàn bộ checkpoint — key = "pShardId:vShardId". */
  public Map<String, PartitionCheckpoint> snapshot() {
    return Map.copyOf(cache);
  }

  public String consumerInstanceId() {
    return consumerInstanceId;
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  private String cacheKey(int pShardId, int vShardId) {
    return pShardId + ":" + vShardId;
  }
}
