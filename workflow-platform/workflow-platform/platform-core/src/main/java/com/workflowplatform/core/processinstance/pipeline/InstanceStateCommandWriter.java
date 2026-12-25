package com.workflowplatform.core.processinstance.pipeline;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition.ResizeCoordinator;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.projection.ProjectionPendingEntry;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state.KeySpace;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state.PShardStateStore;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state.PShardStateStoreRegistry;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state.StoreWriteLock;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Ghi state của process instance từ COMMAND PATH (suspend/resume/terminate).
 *
 * <p>Zeebe KHÔNG emit event riêng cho suspend/resume — nếu command path không ghi state, reducer sẽ
 * không bao giờ thấy các transition này. Đây là "lỗ hổng" giữa command path và export path.
 *
 * <p><b>Cơ chế position:</b> command write dùng {@code System.nanoTime()} làm position giả — luôn
 * lớn hơn mọi Zeebe position. Nếu Zeebe emit event sau đó với position nhỏ hơn, reducer sẽ skip.
 * Nếu Zeebe emit ELEMENT_COMPLETED với position lớn hơn (không xảy ra vì nanoTime ~1e18), reducer
 * thắng — hành vi đúng (instance complete thì complete, không giữ suspend mãi).
 *
 * <p><b>Race:</b> acquire per-shard StoreWriteLock — cùng lock với reducer dùng. Đảm bảo
 * read-modify-write không race.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class InstanceStateCommandWriter {

  private final PShardStateStoreRegistry stateStores;
  private final ResizeCoordinator resizeCoordinator;
  private final StoreWriteLock writeLock;

  /** Cập nhật status của process instance. */
  public void updateStatus(long zeebeProcessInstanceKey, String newStatus) {
    int pShardId = shardFor(zeebeProcessInstanceKey);
    PShardStateStore store = stateStores.get(pShardId);

    var lock = writeLock.forShard(pShardId);
    lock.lock();
    try {
      ProcessInstanceState current =
          store
              .get(KeySpace.PROCESS_INSTANCE, zeebeProcessInstanceKey, ProcessInstanceState.class)
              .orElse(null);
      if (current == null) {
        log.warn(
            "command_state_write_skipped reason=state_not_found zeebeKey={}",
            zeebeProcessInstanceKey);
        return;
      }

      long commandPosition = System.nanoTime();
      ProcessInstanceState next = current.withStatus(newStatus, Instant.now(), commandPosition);

      try (var batch = store.newBatch()) {
        store.put(KeySpace.PROCESS_INSTANCE, zeebeProcessInstanceKey, next, batch);
        store.putProjectionPending(
            new ProjectionPendingEntry(
                commandPosition, "PROCESS_INSTANCE", zeebeProcessInstanceKey),
            batch);
        store.write(batch);
      }

      log.info(
          "command_state_written zeebeKey={} status={} position={}",
          zeebeProcessInstanceKey,
          newStatus,
          commandPosition);
    } finally {
      lock.unlock();
    }
  }

  /**
   * Khởi tạo ProcessInstanceState trong RocksDB từ command path.
   *
   * <p>Mục đích: - Seed trạng thái trước khi Zeebe Export gửi các event đầu tiên. - Giúp
   * ProcessInstanceReducer sử dụng state đã có. - Không cần truy vấn ProcessDefinitionRepository
   * khi xử lý event.
   */
  public void ensureInitialState(
      long zeebeProcessInstanceKey,
      UUID environmentId,
      UUID processDefinitionId,
      Integer processVersion,
      String processKey,
      String businessKey,
      Instant startedAt) {

    if (zeebeProcessInstanceKey <= 0
        || environmentId == null
        || processDefinitionId == null
        || processKey == null
        || processKey.isBlank()
        || startedAt == null) {
      throw new IllegalArgumentException("Invalid process instance initial state");
    }

    int pShardId = shardFor(zeebeProcessInstanceKey);
    PShardStateStore store = stateStores.get(pShardId);

    var lock = writeLock.forShard(pShardId);
    lock.lock();

    try {
      // Không ghi đè state đã được Export tạo trước đó.
      var existing =
          store.get(KeySpace.PROCESS_INSTANCE, zeebeProcessInstanceKey, ProcessInstanceState.class);

      if (existing.isPresent()) {
        log.debug(
            "command_state_seed_skipped zeebeKey={} reason=already_exists",
            zeebeProcessInstanceKey);
        return;
      }

      ProcessInstanceState initial =
          ProcessInstanceState.initial(
              zeebeProcessInstanceKey,
              environmentId,
              processDefinitionId,
              processVersion,
              processKey,
              startedAt);

      if (businessKey != null && !businessKey.isBlank()) {
        initial = initial.withBusinessKey(businessKey);
      }

      try (var batch = store.newBatch()) {
        store.put(KeySpace.PROCESS_INSTANCE, zeebeProcessInstanceKey, initial, batch);

        store.write(batch);
      }

      log.info(
          "command_state_seeded zeebeKey={} processInstanceId={} "
              + "environmentId={} processKey={} pShard={}",
          zeebeProcessInstanceKey,
          initial.id(),
          environmentId,
          processKey,
          pShardId);

    } finally {
      lock.unlock();
    }
  }

  private int shardFor(long zeebeProcessInstanceKey) {
    // Route theo cùng công thức với PartitionRouter.routeToVirtualShard.
    // Không có record nên không dùng được router cũ — replicate logic:
    int vShardId =
        com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition
            .JumpConsistentHash.hash(
            zeebeProcessInstanceKey, resizeCoordinator.currentAssignment().virtualShardCount());
    return resizeCoordinator.currentAssignment().physicalShardFor(vShardId);
  }
}
