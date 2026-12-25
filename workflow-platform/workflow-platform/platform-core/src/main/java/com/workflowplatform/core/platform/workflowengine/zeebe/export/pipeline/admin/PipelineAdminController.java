package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.admin;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportDeadLetterEntity;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.batch.BatchConfig;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.batch.BatchPipelineLifecycle;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition.PartitionAssignment;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition.ResizeCoordinator;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.projection.ProjectionOutboxRegistry;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state.PShardStateStore;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state.PShardStateStoreRegistry;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.repository.ZeebeExportDeadLetterRepository;
import com.workflowplatform.core.shared.web.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Admin API cho Zeebe Export Pipeline.
 *
 * <p>Cung cấp:
 *
 * <ul>
 *   <li>Xem trạng thái WAL, partition, batch, backpressure — qua {@link PipelineStatsService}.
 *   <li>Resize số physical shard runtime.
 *   <li>Xem dead letters.
 *   <li>Điều chỉnh batch size / linger.
 * </ul>
 */
@RestController
@RequestMapping("/api/v1/zeebe-export/pipeline")
@Tag(name = "Zeebe Export Pipeline", description = "Admin API for export pipeline")
@RequiredArgsConstructor
public class PipelineAdminController {

  private final BatchConfig batchConfig;
  private final ResizeCoordinator resizeCoordinator;
  private final ZeebeExportDeadLetterRepository deadLetterRepository;
  private final BatchPipelineLifecycle lifecycle;
  private final PipelineStatsService pipelineStatsService;
  private final DeadLetterReplayService deadLetterReplayService;
  private final PShardStateStoreRegistry stateStores;
  private final ProjectionOutboxRegistry projectionOutbox;

  // ============================================================
  // STATS
  // ============================================================

  @Operation(summary = "Get pipeline stats")
  @GetMapping("/stats")
  public ResponseEntity<ApiResponse<PipelineStatsService.PipelineStats>> stats() {
    return ResponseEntity.ok(ApiResponse.success(pipelineStatsService.snapshot()));
  }

  /** Đọc chính xác số lượng dữ liệu đang chờ đồng bộ từ RocksDB. API không phụ thuộc PostgreSQL. */
  @Operation(summary = "Get exact projection pending counts from RocksDB")
  @GetMapping("/projection-pending")
  public ResponseEntity<ApiResponse<ProjectionPendingSnapshot>> projectionPending() {

    List<ProjectionShardPending> shards =
        projectionOutbox.exactPendingCountsByShard().stream()
            .map(item -> new ProjectionShardPending(item.physicalShardId(), item.pendingCount()))
            .toList();

    long totalPendingCount = shards.stream().mapToLong(ProjectionShardPending::pendingCount).sum();

    ProjectionPendingSnapshot snapshot =
        new ProjectionPendingSnapshot(
            totalPendingCount,
            shards.size(),
            projectionOutbox.totalProjected(),
            projectionOutbox.totalFailed(),
            "EXACT_PER_SHARD",
            Instant.now(),
            shards);

    return ResponseEntity.ok(ApiResponse.success(snapshot));
  }

  // ============================================================
  // PARTITIONS
  // ============================================================

  @Operation(summary = "Get partition assignment")
  @GetMapping("/partitions")
  public ResponseEntity<ApiResponse<PartitionAssignmentView>> partitions() {
    PartitionAssignment assignment = resizeCoordinator.currentAssignment();

    Map<Integer, List<Integer>> view = new LinkedHashMap<>();
    for (int p = 0; p < assignment.physicalShardCount(); p++) {
      view.put(p, assignment.virtualShardsFor(p));
    }

    return ResponseEntity.ok(
        ApiResponse.success(
            new PartitionAssignmentView(
                assignment.virtualShardCount(), assignment.physicalShardCount(), view)));
  }

  @Operation(summary = "Resize physical shard count")
  @PutMapping("/partitions/resize")
  public ResponseEntity<ApiResponse<ResizeResult>> resize(
      @RequestParam("physicalShardCount") int newCount) {

    Instant startedAt = Instant.now();
    BatchPipelineLifecycle.ResizeOutcome outcome = lifecycle.resize(newCount);

    PartitionAssignment result = resizeCoordinator.currentAssignment();
    Instant completedAt = Instant.now();

    return ResponseEntity.ok(
        ApiResponse.success(
            new ResizeResult(
                result.virtualShardCount(),
                result.physicalShardCount(),
                outcome.spawned(),
                startedAt,
                completedAt)));
  }

  @GetMapping("/partitions/{partitionId}/checkpoint")
  public ResponseEntity<ApiResponse<Map<Integer, Long>>> checkpoint(@PathVariable int partitionId) {
    PShardStateStore store = stateStores.get(partitionId);
    // Trả empty map khi chưa có checkpoint — không phải lỗi.
    return ResponseEntity.ok(ApiResponse.success(store.allCheckpoints()));
  }

  // ============================================================
  // BATCH CONFIG
  // ============================================================

  @Operation(summary = "Get batch config")
  @GetMapping("/batch")
  public ResponseEntity<ApiResponse<BatchConfigView>> getBatchConfig() {
    return ResponseEntity.ok(
        ApiResponse.success(
            new BatchConfigView(
                batchConfig.size(),
                batchConfig.lingerMs(),
                batchConfig.maxBatchBytes(),
                batchConfig.checkpointIntervalBatches())));
  }

  @Operation(summary = "Update batch config")
  @PutMapping("/batch")
  public ResponseEntity<ApiResponse<BatchConfigView>> updateBatchConfig(
      @RequestParam(value = "size", required = false) Integer size,
      @RequestParam(value = "lingerMs", required = false) Long lingerMs,
      @RequestParam(value = "maxBatchBytes", required = false) Long maxBatchBytes) {

    if (size != null) batchConfig.setSize(size);
    if (lingerMs != null) batchConfig.setLingerMs(lingerMs);
    if (maxBatchBytes != null) batchConfig.setMaxBatchBytes(maxBatchBytes);

    return getBatchConfig();
  }

  // ============================================================
  // DEAD LETTERS
  // ============================================================

  @Operation(summary = "List unresolved dead letters")
  @GetMapping("/dead-letters")
  public ResponseEntity<ApiResponse<List<ZeebeExportDeadLetterEntity>>> deadLetters(
      @RequestParam(value = "limit", defaultValue = "50") int limit) {
    List<ZeebeExportDeadLetterEntity> list =
        deadLetterRepository.findByResolvedAtIsNullOrderByFailedAtDesc(
            PageRequest.of(0, Math.min(limit, 200)));
    return ResponseEntity.ok(ApiResponse.success(list));
  }

  @Operation(summary = "Replay one dead letter")
  @PostMapping("/dead-letters/{id}/replay")
  public ResponseEntity<ApiResponse<DeadLetterReplayService.ReplayResult>> replayDeadLetter(
      @PathVariable UUID id) {
    return ResponseEntity.ok(ApiResponse.success(deadLetterReplayService.replay(id)));
  }

  @Operation(summary = "Replay all unresolved dead letters")
  @PostMapping("/dead-letters/replay-all")
  public ResponseEntity<ApiResponse<DeadLetterReplayService.BulkReplayResult>> replayAllDeadLetters(
      @RequestParam(value = "valueType", required = false) String valueType,
      @RequestParam(value = "limit", defaultValue = "200") int limit) {
    return ResponseEntity.ok(
        ApiResponse.success(deadLetterReplayService.replayAll(valueType, limit)));
  }

  // ============================================================
  // DTO (giữ nguyên các record còn dùng)
  // ============================================================

  public record PartitionAssignmentView(
      int virtualShardCount, int physicalShardCount, Map<Integer, List<Integer>> pShardToVShards) {}

  public record ResizeResult(
      int virtualShardCount,
      int physicalShardCount,
      int spawnedPipelines,
      Instant startedAt,
      Instant completedAt) {}

  public record BatchConfigView(
      int size, long lingerMs, long maxBatchBytes, int checkpointInterval) {}

  public record ProjectionPendingSnapshot(
      long totalPendingCount,
      int physicalShardCount,
      long projectionTotalProjected,
      long projectionTotalFailed,
      String countAccuracy,
      Instant sampledAt,
      List<ProjectionShardPending> shards) {}

  public record ProjectionShardPending(int physicalShardId, long pendingCount) {}
}
