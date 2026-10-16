package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.admin;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportDeadLetterEntity;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.batch.BatchConfig;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.batch.BatchPipelineLifecycle;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition.PartitionAssignment;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition.ResizeCoordinator;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.recovery.CheckpointService;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.recovery.PartitionCheckpoint;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.repository.ZeebeExportDeadLetterRepository;
import com.workflowplatform.core.shared.web.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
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
public class PipelineAdminController {

  private final CheckpointService checkpointService;
  private final BatchConfig batchConfig;
  private final ResizeCoordinator resizeCoordinator;
  private final ZeebeExportDeadLetterRepository deadLetterRepository;
  private final BatchPipelineLifecycle lifecycle;
  private final PipelineStatsService pipelineStatsService;

  public PipelineAdminController(
      CheckpointService checkpointService,
      BatchConfig batchConfig,
      ResizeCoordinator resizeCoordinator,
      ZeebeExportDeadLetterRepository deadLetterRepository,
      BatchPipelineLifecycle lifecycle,
      PipelineStatsService pipelineStatsService) {
    this.checkpointService = checkpointService;
    this.batchConfig = batchConfig;
    this.resizeCoordinator = resizeCoordinator;
    this.deadLetterRepository = deadLetterRepository;
    this.lifecycle = lifecycle;
    this.pipelineStatsService = pipelineStatsService;
  }

  // ============================================================
  // STATS
  // ============================================================

  @Operation(summary = "Get pipeline stats")
  @GetMapping("/stats")
  public ResponseEntity<ApiResponse<PipelineStatsService.PipelineStats>> stats() {
    return ResponseEntity.ok(ApiResponse.success(pipelineStatsService.snapshot()));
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

  @Operation(summary = "Get checkpoints for a specific partition (all vShards)")
  @GetMapping("/partitions/{partitionId}/checkpoint")
  public ResponseEntity<ApiResponse<List<PartitionCheckpoint>>> checkpoint(
      @PathVariable int partitionId) {
    List<PartitionCheckpoint> checkpoints =
        checkpointService.snapshot().values().stream()
            .filter(cp -> cp.partitionId() == partitionId)
            .sorted(java.util.Comparator.comparingInt(PartitionCheckpoint::virtualShardId))
            .toList();
    if (checkpoints.isEmpty()) {
      throw new IllegalArgumentException("No checkpoint for partition " + partitionId);
    }
    return ResponseEntity.ok(ApiResponse.success(checkpoints));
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
}
